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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import sh.kakarot.trenchr.domain.SwapSide
import sh.kakarot.trenchr.ui.screens.TrenchrAppScaffold
import sh.kakarot.trenchr.ui.theme.TrenchrTheme
import sh.kakarot.trenchr.worker.NotificationHelper

class MainActivity : ComponentActivity() {
    private val viewModel: TrenchrViewModel by viewModels()

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.handleSharedImageUri(uri)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled seamlessly */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        handleIncomingIntent(intent)

        setContent {
            TrenchrTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler(enabled = state.showTokenDetail) {
                    viewModel.closeTokenDetail()
                }

                TrenchrAppScaffold(
                    state = state,
                    onSelectNavTab = viewModel::selectNavTab,
                    onSelectMarketTab = viewModel::selectMarketTab,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onSubmitSearch = viewModel::submitSearch,
                    onClearSearch = viewModel::clearSearch,
                    onScanImageClick = {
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

        // Deep link from triggered push alert (opens straight to Sell) or Glance Home-Screen Widget
        val deepMint = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_MINT)
        if (!deepMint.isNullOrBlank()) {
            val openSwap = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_SWAP, false)
            viewModel.openTokenByQuery(
                deepMint,
                openSwapSideAfterLoad = if (openSwap) SwapSide.SELL else null,
            )
            return
        }

        // Silent Android Share Sheet (ACTION_SEND from X, Telegram, Discord, Photos)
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
