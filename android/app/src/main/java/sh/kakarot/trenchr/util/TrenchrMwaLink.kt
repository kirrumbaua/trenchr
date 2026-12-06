package sh.kakarot.trenchr.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.funkatronics.encoders.Base58
import com.solana.mobilewalletadapter.clientlib.protocol.JsonRpc20Client
import com.solana.mobilewalletadapter.clientlib.protocol.MobileWalletAdapterClient
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationIntentCreator
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationScenario
import com.solana.mobilewalletadapter.common.ProtocolContract
import com.solana.mobilewalletadapter.common.protocol.SessionProperties
import com.solana.mobilewalletadapter.common.signin.SignInWithSolana
import com.solana.mobilewalletadapter.common.util.NotifyOnCompleteFuture
import com.solanamobile.seekerconnect.SeekerAccount
import com.solanamobile.seekerconnect.SeekerAuthorization
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.SeekerLink
import com.solanamobile.seekerconnect.SeekerSignAndSendOptions
import com.solanamobile.seekerconnect.SeekerSignInPayload
import com.solanamobile.seekerconnect.SeekerSignInResult
import com.solanamobile.seekerconnect.SeekerWallet
import com.solanamobile.seekerconnect.SeekerWalletCapabilities
import com.solanamobile.seekerconnect.WalletAvailability
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Hardened SeekerLink implementation over official Solana Mobile Wallet Adapter.
 *
 * Fixes two real-world Android MWA issues seen with singleTask wallets (e.g. Phantom):
 * 1. Android immediately fires onActivityResult(RESULT_CANCELED) at t ~ 0ms when launching
 *    an already-warm singleTask wallet (START_DELIVERED_TO_TOP). Stock MwaSeekerLink calls
 *    scenario.close() in that callback, silently killing Tap #1 before the wallet connects.
 *    We ignore early singleTask cancellations and instead cancel only when the host activity
 *    actually pauses and later resumes without establishing a session.
 * 2. When a wallet completes authorization/signing without calling finish(), we cleanly pop
 *    back to Trenchr via CLEAR_TOP | SINGLE_TOP so the user snaps straight back to Trenchr
 *    and Recent Apps never stays stuck showing the wallet inside Trenchr's task card.
 */
class TrenchrMwaLink(
    context: Context,
) : SeekerLink<ComponentActivity> {

    private val packageManager: PackageManager = context.applicationContext.packageManager
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun walletAvailability(config: SeekerConnectConfig): WalletAvailability {
        return when {
            walletFor(config.firstConnectWalletBaseUri) != null -> WalletAvailability.CERTIFIED
            mwaWallets().isNotEmpty() -> WalletAvailability.OTHER
            else -> WalletAvailability.NONE
        }
    }

    override suspend fun <T> transact(
        host: ComponentActivity,
        config: SeekerConnectConfig,
        walletUriBase: String?,
        block: suspend (SeekerWallet) -> T,
    ): T {
        val (targetUri, targetPkg) = target(config, walletUriBase)
        val scenario = LocalAssociationScenario(SESSION_TIMEOUT_MS)
        val associationIntent = LocalAssociationIntentCreator.createAssociationIntent(
            targetUri,
            scenario.port,
            scenario.session,
        ).apply {
            if (targetPkg != null) setPackage(targetPkg)
        }

        val established = scenario.start()
        var launcher: ActivityResultLauncher<Intent>? = null
        var lifecycleObserver: DefaultLifecycleObserver? = null
        val leftForWallet = AtomicBoolean(false)
        val launchedAtMs = SystemClock.elapsedRealtime()
        var succeeded = false

        try {
            withContext(Dispatchers.Main.immediate) {
                val observer = object : DefaultLifecycleObserver {
                    override fun onPause(owner: LifecycleOwner) {
                        leftForWallet.set(true)
                    }

                    override fun onResume(owner: LifecycleOwner) {
                        if (leftForWallet.get() && !established.isDone) {
                            mainHandler.postDelayed({
                                val stillResumed = host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                                if (stillResumed && !established.isDone) {
                                    runCatching { scenario.close() }
                                }
                            }, RESUME_CANCEL_GRACE_MS)
                        }
                    }
                }
                lifecycleObserver = observer
                host.lifecycle.addObserver(observer)

                val key = "trenchr_mwa_${UUID.randomUUID()}"
                launcher = host.activityResultRegistry.register(
                    key,
                    ActivityResultContracts.StartActivityForResult(),
                ) { _ ->
                    val elapsedMs = SystemClock.elapsedRealtime() - launchedAtMs
                    val isResumed = host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    if (shouldAbortOnActivityResult(elapsedMs, leftForWallet.get(), isResumed, established.isDone)) {
                        runCatching { scenario.close() }
                    }
                }

                try {
                    launcher?.launch(associationIntent)
                } catch (e: ActivityNotFoundException) {
                    throw SeekerConnectException(
                        SeekerConnectException.Code.NO_WALLET_FOUND,
                        "No Solana Mobile Wallet Adapter wallet is installed",
                        e,
                    )
                }
            }

            val client: MobileWalletAdapterClient = withTimeoutOrNull(config.associationTimeoutMs) {
                established.awaitResult()
            } ?: throw SeekerConnectException(
                SeekerConnectException.Code.ASSOCIATION_FAILED,
                "Timed out waiting for wallet connection (${config.associationTimeoutMs}ms)",
            )

            val protocolVersion = scenario.session.sessionProperties.protocolVersion
                ?: SessionProperties.ProtocolVersion.LEGACY
            val wallet = TrenchrMwaWallet(client, protocolVersion, config)
            val result = block(wallet)
            succeeded = true
            return result
        } finally {
            withContext(NonCancellable) {
                runCatching {
                    withTimeoutOrNull(CLOSE_TIMEOUT_MS) {
                        scenario.close().awaitResult()
                    }
                }
                withContext(Dispatchers.Main.immediate) {
                    lifecycleObserver?.let { runCatching { host.lifecycle.removeObserver(it) } }
                    launcher?.let { runCatching { it.unregister() } }
                }
                if (succeeded) {
                    // Allow the wallet 250ms to finish cleanly on its own (Seed Vault / Solflare).
                    // If a singleTask wallet stays open on top of Trenchr's task stack, pop back cleanly.
                    delay(RETURN_GRACE_MS)
                    withContext(Dispatchers.Main.immediate) {
                        if (!host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            runCatching {
                                val returnIntent = Intent(host, host::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                                host.startActivity(returnIntent)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun target(config: SeekerConnectConfig, walletUriBase: String?): Pair<Uri?, String?> {
        val candidates = listOfNotNull(walletUriBase, config.firstConnectWalletBaseUri)
        for (raw in candidates) {
            val pkg = walletFor(raw)
            if (pkg != null) {
                return Uri.parse(raw) to pkg
            }
        }
        if (mwaWallets().isEmpty()) {
            throw SeekerConnectException(
                SeekerConnectException.Code.NO_WALLET_FOUND,
                "No Mobile Wallet Adapter wallet is installed",
            )
        }
        return null to null
    }

    private fun walletFor(baseUri: String): String? {
        val intent = viewIntent(associationUri(Uri.parse(baseUri)))
        val pkg = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
            ?.packageName
            ?: return null
        return if (pkg in mwaWallets()) pkg else null
    }

    private fun mwaWallets(): Set<String> {
        val intent = viewIntent(associationUri(null))
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

    private fun viewIntent(uri: Uri): Intent =
        Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)

    private fun associationUri(base: Uri?): Uri {
        val builder = base?.buildUpon()?.clearQuery()?.fragment(null)
            ?: Uri.Builder().scheme("solana-wallet")
        return builder.appendEncodedPath("v1/associate/local").build()
    }

    companion object {
        private const val SESSION_TIMEOUT_MS = 90_000
        private const val CLOSE_TIMEOUT_MS = 3_000L
        private const val SINGLE_TASK_GUARD_MS = 1_500L
        private const val RESUME_CANCEL_GRACE_MS = 900L
        private const val RETURN_GRACE_MS = 250L

        /**
         * Pure helper verified by unit tests: prevents immediate singleTask RESULT_CANCELED
         * callbacks (elapsed < 1.5s or host never left foreground) from killing Tap #1.
         */
        internal fun shouldAbortOnActivityResult(
            elapsedMs: Long,
            leftForWallet: Boolean,
            hostResumed: Boolean,
            sessionEstablished: Boolean,
        ): Boolean {
            if (sessionEstablished) return false
            if (!leftForWallet) return false
            if (!hostResumed) return false
            return elapsedMs >= SINGLE_TASK_GUARD_MS
        }
    }
}

private class TrenchrMwaWallet(
    private val client: MobileWalletAdapterClient,
    private val protocolVersion: SessionProperties.ProtocolVersion,
    config: SeekerConnectConfig,
) : SeekerWallet {

    private val identityUri: Uri? = config.identity.uri?.let { Uri.parse(it) }
    private val iconUri: Uri? = config.identity.icon?.let { Uri.parse(it) }
    private val identityName: String? = config.identity.name

    override suspend fun authorize(
        chain: String?,
        authToken: String?,
        signInPayload: SeekerSignInPayload?,
    ): SeekerAuthorization {
        val siwsPayload = signInPayload?.toMwa()
        val resolvedChain = chain ?: "solana:mainnet"
        val result = if (protocolVersion == SessionProperties.ProtocolVersion.LEGACY) {
            val legacyCluster = LEGACY_CLUSTERS[resolvedChain] ?: "mainnet-beta"
            if (authToken != null && siwsPayload == null) {
                rpcCall { client.reauthorize(identityUri, iconUri, identityName, authToken) }
            } else {
                rpcCall { client.authorize(identityUri, iconUri, identityName, legacyCluster) }
            }
        } else {
            rpcCall {
                client.authorize(
                    identityUri,
                    iconUri,
                    identityName,
                    resolvedChain,
                    authToken,
                    null,
                    null,
                    siwsPayload,
                )
            }
        }

        val accounts = result.accounts?.takeIf { it.isNotEmpty() }?.map { acc ->
            SeekerAccount(
                address = Base58.encodeToString(acc.publicKey),
                publicKey = acc.publicKey,
                label = acc.accountLabel,
            )
        } ?: listOf(
            SeekerAccount(
                address = Base58.encodeToString(result.publicKey),
                publicKey = result.publicKey,
                label = result.accountLabel,
            )
        )

        var mappedSignIn = result.signInResult?.let { sr ->
            SeekerSignInResult(
                address = Base58.encodeToString(sr.publicKey),
                publicKey = sr.publicKey,
                signedMessage = sr.signedMessage,
                signature = sr.signature,
            )
        }

        // Legacy wallets without native authorize+signIn fall back to signing the SIWS message.
        if (siwsPayload != null && mappedSignIn == null && accounts.isNotEmpty()) {
            val primary = accounts.first()
            val messageBytes = siwsPayload.prepareMessage(primary.address).toByteArray(StandardCharsets.UTF_8)
            val signed = rpcCall {
                client.signMessagesDetached(arrayOf(messageBytes), arrayOf(primary.publicKey))
            }
            val sig = signed.messages.firstOrNull()?.signatures?.firstOrNull()
                ?: throw SeekerConnectException(
                    SeekerConnectException.Code.WALLET_ERROR,
                    "Wallet did not return a sign-in signature",
                )
            mappedSignIn = SeekerSignInResult(
                address = primary.address,
                publicKey = primary.publicKey,
                signedMessage = messageBytes,
                signature = sig,
            )
        }

        return SeekerAuthorization(
            accounts = accounts,
            authToken = result.authToken,
            walletUriBase = result.walletUriBase?.toString(),
            signInResult = mappedSignIn,
        )
    }

    override suspend fun deauthorize(authToken: String) {
        rpcCall { client.deauthorize(authToken) }
    }

    override suspend fun getCapabilities(): SeekerWalletCapabilities {
        val caps = rpcCall { client.getCapabilities() }
        return SeekerWalletCapabilities(
            maxMessagesPerRequest = caps.maxMessagesPerSigningRequest,
            maxTransactionsPerRequest = caps.maxTransactionsPerSigningRequest,
            supportedTransactionVersions = caps.supportedTransactionVersions?.toList().orEmpty(),
            features = caps.supportedOptionalFeatures?.toList().orEmpty(),
            supportsSignAndSendTransactions = caps.supportsSignAndSendTransactions,
        )
    }

    override suspend fun signMessages(
        addresses: List<String>,
        messages: List<ByteArray>,
    ): List<ByteArray> {
        val rawAddrs = addresses.map { Base58.decode(it) }.toTypedArray()
        val result = rpcCall { client.signMessagesDetached(messages.toTypedArray(), rawAddrs) }
        return result.messages.map { msg ->
            msg.signatures.firstOrNull() ?: throw SeekerConnectException(
                SeekerConnectException.Code.WALLET_ERROR,
                "Missing signature for signed message",
            )
        }
    }

    override suspend fun signTransactions(transactions: List<ByteArray>): List<ByteArray> {
        val result = rpcCall { client.signTransactions(transactions.toTypedArray()) }
        return result.signedPayloads.toList()
    }

    override suspend fun signAndSendTransactions(
        payloads: List<ByteArray>,
        options: SeekerSignAndSendOptions?,
    ): List<ByteArray> {
        val result = if (protocolVersion == SessionProperties.ProtocolVersion.LEGACY) {
            rpcCall { client.signAndSendTransactions(payloads.toTypedArray(), options?.minContextSlot) }
        } else {
            rpcCall {
                client.signAndSendTransactions(
                    payloads.toTypedArray(),
                    options?.minContextSlot,
                    options?.commitment,
                    options?.skipPreflight,
                    options?.maxRetries,
                    options?.waitForCommitmentToSendNextTransaction,
                )
            }
        }
        return result.signatures.toList()
    }

    private fun SeekerSignInPayload.toMwa(): SignInWithSolana.Payload {
        return SignInWithSolana.Payload(
            domain,
            address,
            statement,
            uri?.let { Uri.parse(it) },
            version,
            chainId,
            nonce,
            issuedAt,
            expirationTime,
            notBefore,
            requestId,
            resources?.map { Uri.parse(it) }?.toTypedArray(),
        )
    }

    private suspend fun <T> rpcCall(block: () -> NotifyOnCompleteFuture<T>): T {
        return try {
            withContext(Dispatchers.IO) { block() }.awaitResult()
        } catch (e: SeekerConnectException) {
            throw e
        } catch (e: JsonRpc20Client.JsonRpc20RemoteException) {
            val code = when (e.code) {
                ProtocolContract.ERROR_AUTHORIZATION_FAILED -> SeekerConnectException.Code.AUTHORIZATION_DECLINED
                ProtocolContract.ERROR_NOT_SIGNED -> SeekerConnectException.Code.REQUEST_DECLINED
                else -> SeekerConnectException.Code.WALLET_ERROR
            }
            throw SeekerConnectException(code, e.message ?: "Wallet rejected request", e)
        } catch (e: Exception) {
            throw SeekerConnectException(
                SeekerConnectException.Code.WALLET_ERROR,
                e.message ?: "Wallet request failed",
                e,
            )
        }
    }

    companion object {
        private val LEGACY_CLUSTERS = mapOf(
            "solana:mainnet" to "mainnet-beta",
            "solana:devnet" to "devnet",
            "solana:testnet" to "testnet",
        )
    }
}

private suspend fun <T> NotifyOnCompleteFuture<T>.awaitResult(): T =
    suspendCancellableCoroutine { cont ->
        notifyOnComplete { future ->
            if (!cont.isActive) return@notifyOnComplete
            try {
                cont.resume(future.get())
            } catch (e: CancellationException) {
                cont.resumeWithException(
                    SeekerConnectException(
                        SeekerConnectException.Code.CANCELLED,
                        "Wallet connection cancelled",
                        e,
                    )
                )
            } catch (e: ExecutionException) {
                val cause = e.cause ?: e
                when {
                    cause is CancellationException -> cont.resumeWithException(
                        SeekerConnectException(
                            SeekerConnectException.Code.CANCELLED,
                            "Wallet connection cancelled",
                            cause,
                        )
                    )
                    cause is JsonRpc20Client.JsonRpc20RemoteException -> {
                        val code = when (cause.code) {
                            ProtocolContract.ERROR_AUTHORIZATION_FAILED -> SeekerConnectException.Code.AUTHORIZATION_DECLINED
                            ProtocolContract.ERROR_NOT_SIGNED -> SeekerConnectException.Code.REQUEST_DECLINED
                            else -> SeekerConnectException.Code.WALLET_ERROR
                        }
                        cont.resumeWithException(
                            SeekerConnectException(code, cause.message ?: "Wallet rejected request", cause)
                        )
                    }
                    else -> cont.resumeWithException(
                        SeekerConnectException(
                            SeekerConnectException.Code.ASSOCIATION_FAILED,
                            cause.message ?: "Wallet association failed",
                            cause,
                        )
                    )
                }
            } catch (e: Throwable) {
                cont.resumeWithException(e)
            }
        }
    }
