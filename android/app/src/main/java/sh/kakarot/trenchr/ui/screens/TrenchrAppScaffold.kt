package sh.kakarot.trenchr.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import sh.kakarot.trenchr.TrenchrTab
import sh.kakarot.trenchr.TrenchrUiState
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.SwapSide
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.ui.components.AlertsNavIcon
import sh.kakarot.trenchr.ui.components.MarketsNavIcon
import sh.kakarot.trenchr.ui.components.TrenchrMark
import sh.kakarot.trenchr.ui.components.WalletNavIcon
import sh.kakarot.trenchr.ui.theme.LocalReducedMotion
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun TrenchrAppScaffold(
    state: TrenchrUiState,
    hasCameraPermission: Boolean = false,
    onSelectNavTab: (TrenchrTab) -> Unit,
    onSelectMarketTab: (MarketTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onOpenCameraScanner: () -> Unit,
    onRequestCameraPermission: () -> Unit = {},
    onDismissCameraScanner: () -> Unit = {},
    onCameraScanDetected: (String) -> Unit = {},
    onPickGalleryImage: () -> Unit = {},
    onOpenClipboardCandidate: () -> Unit,
    onDismissClipboardCandidate: () -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenToken: (MarketToken) -> Unit,
    onOpenTokenQuery: (String) -> Unit,
    onCloseTokenDetail: () -> Unit,
    onSelectChartRange: (ChartRange) -> Unit,
    onTogglePinWidget: () -> Unit,
    onOpenSwapSheet: (SwapSide) -> Unit,
    onDismissSwapSheet: () -> Unit,
    onSelectSwapSide: (SwapSide) -> Unit,
    onSwapAmountChange: (String) -> Unit,
    onSelectSlippage: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onOpenAlertSheet: () -> Unit,
    onDismissAlertSheet: () -> Unit,
    onArmExitGuard: () -> Unit,
    onSaveAlert: (AlertType, Double) -> Unit,
    onInspectTraderWallet: (String) -> Unit,
    onDismissTraderXRay: () -> Unit,
    onSelectXRayHolding: (WalletHolding) -> Unit,
    onCheckAlertsNow: () -> Unit,
    onDeleteAlert: (String) -> Unit,
    onConnectWallet: () -> Unit,
    onVerifySeeker: () -> Unit,
    onRefreshPortfolio: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSelectCluster: (String) -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
    onSellHoldingClick: (WalletHolding) -> Unit,
    onWatchWalletQueryChange: (String) -> Unit = {},
    onSubmitWatchWallet: () -> Unit = {},
    onWatchPresetWallet: (String) -> Unit = {},
    onClearWatchedWallet: () -> Unit = {},
) {
    val reducedMotion = LocalReducedMotion.current

    if (state.showCameraScanner) {
        CameraScannerScreen(
            hasCameraPermission = hasCameraPermission,
            onRequestPermission = onRequestCameraPermission,
            onPickFromGallery = onPickGalleryImage,
            onDetected = onCameraScanDetected,
            onClose = onDismissCameraScanner,
        )
        return
    }

    val activeMint = state.activeTokenDetail?.token?.mint ?: state.activeTokenQuery
    val activePortfolio = state.walletPortfolio ?: state.watchedPortfolio
    val heldHolding = remember(activePortfolio, activeMint) {
        if (activeMint == null) null
        else activePortfolio?.holdings?.firstOrNull { it.mint == activeMint }
    }
    val activeAlertsCount = remember(state.alerts) {
        state.alerts.count { it.enabled && it.triggeredAt == null }
    }

    AnimatedContent(
        targetState = state.showTokenDetail,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else if (targetState) {
                (slideInHorizontally(tween(180)) { it / 6 } + fadeIn(tween(180))) togetherWith
                    fadeOut(tween(120))
            } else {
                fadeIn(tween(150)) togetherWith
                    (slideOutHorizontally(tween(160)) { it / 6 } + fadeOut(tween(140)))
            }
        },
        label = "screen_transition",
    ) { showingDetail ->
        if (showingDetail) {
            Box(modifier = Modifier.fillMaxSize()) {
                TokenDetailScreen(
                    detail = state.activeTokenDetail,
                    heldHolding = heldHolding,
                    selectedRange = state.selectedChartRange,
                    isLoading = state.isLoadingDetail,
                    isPinnedWidget = activeMint != null && activeMint == state.pinnedWidgetMint,
                    errorMessage = state.detailError,
                    onBack = onCloseTokenDetail,
                    onSelectRange = onSelectChartRange,
                    onTogglePinWidget = onTogglePinWidget,
                    onOpenSwapBuy = { onOpenSwapSheet(SwapSide.BUY) },
                    onOpenSwapSell = { onOpenSwapSheet(SwapSide.SELL) },
                    onOpenAlert = onOpenAlertSheet,
                    onInspectTraderWallet = onInspectTraderWallet,
                )

                val detail = state.activeTokenDetail
                val detailToken = detail?.token
                if (state.showSwapSheet && detail != null && detailToken != null) {
                    SwapModalSheet(
                        token = detailToken,
                        exitRadar = detail.exitRadar,
                        safety = detail.safety,
                        swapSide = state.swapSide,
                        amountText = state.swapAmountText,
                        heldBalance = heldHolding?.balance,
                        slippageBps = state.swapSlippageBps,
                        quote = state.swapQuote,
                        isQuoting = state.isQuotingSwap,
                        isSubmitting = state.isSubmittingSwap,
                        walletConnected = state.walletAddress != null,
                        statusMessage = state.swapStatus,
                        errorMessage = state.swapError,
                        onSelectSide = onSelectSwapSide,
                        onAmountChange = onSwapAmountChange,
                        onSelectSlippage = onSelectSlippage,
                        onExecuteSwap = onExecuteSwap,
                        onDismiss = onDismissSwapSheet,
                    )
                }
                if (state.showAlertSheet && detailToken != null) {
                    CreateAlertModalSheet(
                        token = detailToken,
                        activeAlertsCount = activeAlertsCount,
                        hasSgt = state.hasSgt,
                        onArmExitGuard = onArmExitGuard,
                        onSaveAlert = onSaveAlert,
                        onDismiss = onDismissAlertSheet,
                    )
                }
                if (state.xrayWalletAddress != null) {
                    WalletXRayModalSheet(
                        traderAddress = state.xrayWalletAddress,
                        portfolio = state.xrayPortfolio,
                        isLoading = state.isLoadingXRay,
                        errorMessage = state.xrayError,
                        onSelectHolding = onSelectXRayHolding,
                        onDismiss = onDismissTraderXRay,
                    )
                }
            }
        } else {
            // Adaptive Material 3 chrome: NavigationBar on phones, NavigationRail on tablets/landscape (>=600dp)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TrenchrColors.Black),
            ) {
                val useRail = maxWidth >= 600.dp

                val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
                    Box(modifier = contentMod) {
                        AnimatedContent(
                            targetState = state.activeNavTab,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                                }
                            },
                            label = "tab_transition",
                        ) { tab ->
                            when (tab) {
                                TrenchrTab.MARKETS -> MarketsScreen(
                                    activeTab = state.activeMarketTab,
                                    tokens = state.marketTokens,
                                    searchQuery = state.searchQuery,
                                    searchResults = state.searchResults,
                                    clipboardCandidate = state.clipboardCandidate,
                                    isLoading = state.isLoadingMarkets,
                                    isSearching = state.isSearching,
                                    errorMessage = state.marketsError,
                                    onSelectTab = onSelectMarketTab,
                                    onSearchQueryChange = onSearchQueryChange,
                                    onSubmitSearch = onSubmitSearch,
                                    onClearSearch = onClearSearch,
                                    onOpenCameraScanner = onOpenCameraScanner,
                                    onOpenClipboardCandidate = onOpenClipboardCandidate,
                                    onDismissClipboardCandidate = onDismissClipboardCandidate,
                                    onRefresh = onRefreshMarkets,
                                    onTokenClick = onOpenToken,
                                )
                                TrenchrTab.ALERTS -> AlertsScreen(
                                    alerts = state.alerts,
                                    hasSgt = state.hasSgt,
                                    isChecking = state.isCheckingAlerts,
                                    statusNotice = state.alertsNotice,
                                    onCheckNow = onCheckAlertsNow,
                                    onOpenToken = onOpenTokenQuery,
                                    onDeleteAlert = onDeleteAlert,
                                    onBrowseMarkets = { onSelectNavTab(TrenchrTab.MARKETS) },
                                )
                                TrenchrTab.WALLET -> WalletScreen(
                                    walletAddress = state.walletAddress,
                                    walletAvailability = state.walletAvailability,
                                    portfolio = state.walletPortfolio,
                                    skrDomain = state.skrDomain,
                                    hasSgt = state.hasSgt,
                                    cluster = state.cluster,
                                    isBusy = state.isWalletBusy,
                                    isLoadingPortfolio = state.isLoadingPortfolio,
                                    statusNotice = state.walletNotice,
                                    errorMessage = state.walletError,
                                    watchWalletQuery = state.watchWalletQuery,
                                    watchedPortfolio = state.watchedPortfolio,
                                    isLoadingWatchWallet = state.isLoadingWatchWallet,
                                    watchWalletError = state.watchWalletError,
                                    onConnectWallet = onConnectWallet,
                                    onVerifySeeker = onVerifySeeker,
                                    onRefreshPortfolio = onRefreshPortfolio,
                                    onDisconnectWallet = onDisconnectWallet,
                                    onSelectCluster = onSelectCluster,
                                    onHoldingClick = onHoldingClick,
                                    onSellHoldingClick = onSellHoldingClick,
                                    onWatchWalletQueryChange = onWatchWalletQueryChange,
                                    onSubmitWatchWallet = onSubmitWatchWallet,
                                    onWatchPresetWallet = onWatchPresetWallet,
                                    onClearWatchedWallet = onClearWatchedWallet,
                                )
                            }
                        }
                    }
                }

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                            containerColor = TrenchrColors.Black,
                            header = {
                                Spacer(modifier = Modifier.height(10.dp))
                                TrenchrMark(size = 22.dp, color = TrenchrColors.White)
                                Spacer(modifier = Modifier.height(12.dp))
                            },
                        ) {
                            TrenchrTab.entries.forEach { tab ->
                                val selected = tab == state.activeNavTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectNavTab(tab) },
                                    icon = { NavTabIcon(tab, selected) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = TrenchrColors.White,
                                        selectedTextColor = TrenchrColors.White,
                                        unselectedIconColor = TrenchrColors.TextMuted,
                                        unselectedTextColor = TrenchrColors.TextMuted,
                                        indicatorColor = Color.Transparent,
                                    ),
                                )
                            }
                        }
                        VerticalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                        mainContent(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        mainContent(Modifier.weight(1f).fillMaxWidth())
                        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                        NavigationBar(
                            containerColor = TrenchrColors.Black,
                            tonalElevation = 0.dp,
                            modifier = Modifier.navigationBarsPadding(),
                        ) {
                            TrenchrTab.entries.forEach { tab ->
                                val selected = tab == state.activeNavTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectNavTab(tab) },
                                    icon = { NavTabIcon(tab, selected) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) TrenchrColors.White else TrenchrColors.TextMuted,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TrenchrColors.White,
                                        selectedTextColor = TrenchrColors.White,
                                        unselectedIconColor = TrenchrColors.TextMuted,
                                        unselectedTextColor = TrenchrColors.TextMuted,
                                        indicatorColor = Color.Transparent,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(tab: TrenchrTab, selected: Boolean) {
    val tint: Color = if (selected) TrenchrColors.White else TrenchrColors.TextMuted
    when (tab) {
        TrenchrTab.MARKETS -> MarketsNavIcon(color = tint, size = 21.dp)
        TrenchrTab.ALERTS -> AlertsNavIcon(color = tint, size = 21.dp)
        TrenchrTab.WALLET -> WalletNavIcon(color = tint, size = 21.dp)
    }
}
