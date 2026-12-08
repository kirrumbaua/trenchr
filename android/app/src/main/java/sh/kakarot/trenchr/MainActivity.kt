package sh.kakarot.trenchr

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import sh.kakarot.trenchr.domain.SwapSide
import sh.kakarot.trenchr.ui.screens.TrenchrAppScaffold
import sh.kakarot.trenchr.ui.theme.TrenchrTheme
import sh.kakarot.trenchr.worker.NotificationHelper

class MainActivity : ComponentActivity() {
    private val viewModel: TrenchrViewModel by viewModels()
    private var hasCameraPermission by mutableStateOf(false)

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.dismissCameraScanner()
            viewModel.handleSharedImageUri(uri)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled seamlessly */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleIncomingIntent(intent)

        setContent {
            TrenchrTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                // Complete predictive Android Back stack (never traps or hijacks system Back)
                val canHandleBack = state.showCameraScanner ||
                    state.showSwapSheet ||
                    state.showAlertSheet ||
                    state.xrayWalletAddress != null ||
                    state.showTokenDetail ||
                    state.activeNavTab != TrenchrTab.MARKETS

                BackHandler(enabled = canHandleBack) {
                    when {
                        state.showCameraScanner -> viewModel.dismissCameraScanner()
                        state.showSwapSheet -> viewModel.dismissSwapSheet()
                        state.showAlertSheet -> viewModel.dismissAlertSheet()
                        state.xrayWalletAddress != null -> viewModel.dismissTraderXRay()
                        state.showTokenDetail -> viewModel.closeTokenDetail()
                        state.activeNavTab != TrenchrTab.MARKETS -> viewModel.selectNavTab(TrenchrTab.MARKETS)
                    }
                }

                TrenchrAppScaffold(
                    state = state,
                    hasCameraPermission = hasCameraPermission,
                    onSelectNavTab = viewModel::selectNavTab,
                    onSelectMarketTab = viewModel::selectMarketTab,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSubmitSearch = viewModel::submitSearch,
                    onClearSearch = viewModel::clearSearch,
                    onOpenCameraScanner = {
                        hasCameraPermission = ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                        viewModel.openCameraScanner()
                        if (!hasCameraPermission) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onRequestCameraPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onDismissCameraScanner = viewModel::dismissCameraScanner,
                    onCameraScanDetected = viewModel::onCameraScanDetected,
                    onPickGalleryImage = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenClipboardCandidate = viewModel::openClipboardCandidate,
                    onDismissClipboardCandidate = viewModel::dismissClipboardCandidate,
                    onRefreshMarkets = viewModel::refreshMarkets,
                    onOpenToken = viewModel::openToken,
                    onOpenTokenQuery = { mint -> viewModel.openTokenByQuery(mint) },
                    onCloseTokenDetail = viewModel::closeTokenDetail,
                    onSelectChartRange = viewModel::selectChartRange,
                    onTogglePinWidget = viewModel::togglePinWidget,
                    onOpenSwapSheet = viewModel::openSwapSheet,
                    onDismissSwapSheet = viewModel::dismissSwapSheet,
                    onSelectSwapSide = viewModel::selectSwapSide,
                    onSwapAmountChange = viewModel::onSwapAmountChange,
                    onSelectSlippage = viewModel::onSelectSlippage,
                    onExecuteSwap = { viewModel.executeSwap(this) },
                    onOpenAlertSheet = {
                        requestNotificationsIfNeeded()
                        viewModel.openAlertSheet()
                    },
                    onDismissAlertSheet = viewModel::dismissAlertSheet,
                    onArmExitGuard = {
                        requestNotificationsIfNeeded()
                        viewModel.armExitGuard()
                    },
                    onSaveAlert = viewModel::saveAlert,
                    onInspectTraderWallet = viewModel::inspectTraderWallet,
                    onDismissTraderXRay = viewModel::dismissTraderXRay,
                    onSelectXRayHolding = viewModel::selectXRayHolding,
                    onCheckAlertsNow = viewModel::checkAlertsNow,
                    onDeleteAlert = viewModel::deleteAlert,
                    onConnectWallet = { viewModel.connectWallet(this) },
                    onVerifySeeker = { viewModel.verifySeeker(this) },
                    onRefreshPortfolio = viewModel::refreshCurrentPortfolio,
                    onDisconnectWallet = viewModel::disconnectWallet,
                    onSelectCluster = viewModel::selectCluster,
                    onHoldingClick = viewModel::openHolding,
                    onSellHoldingClick = viewModel::sellHolding,
                    onWatchWalletQueryChange = viewModel::onWatchWalletQueryChange,
                    onSubmitWatchWallet = viewModel::submitWatchWallet,
                    onWatchPresetWallet = viewModel::watchWalletByQuery,
                    onClearWatchedWallet = viewModel::clearWatchedWallet,
                )
                SeekerConnectDialogs(viewModel.dialogs)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            checkClipboardForSolanaCa()
        }
    }

    private fun checkClipboardForSolanaCa() {
        runCatching {
            val mgr = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            if (!mgr.hasPrimaryClip()) return
            val clipText = mgr.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            viewModel.inspectClipboardText(clipText)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val deepMint = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_MINT)
        if (!deepMint.isNullOrBlank()) {
            val openSwap = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_SWAP, false)
            viewModel.openTokenByQuery(
                deepMint,
                openSwapSideAfterLoad = if (openSwap) SwapSide.SELL else null,
            )
            return
        }

        if (intent.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        when {
            mime.startsWith("image/") -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    viewModel.handleSharedImageUri(uri)
                }
            }
            mime.startsWith("text/") -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.handleSharedText(sharedText)
                }
            }
        }
    }
}
