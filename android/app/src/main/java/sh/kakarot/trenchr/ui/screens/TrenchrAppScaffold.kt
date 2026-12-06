package sh.kakarot.trenchr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.TrenchrTab
import sh.kakarot.trenchr.TrenchrUiState
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.ui.components.AlertsNavIcon
import sh.kakarot.trenchr.ui.components.MarketsNavIcon
import sh.kakarot.trenchr.ui.components.WalletNavIcon
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun TrenchrAppScaffold(
    state: TrenchrUiState,
    onSelectNavTab: (TrenchrTab) -> Unit,
    onSelectMarketTab: (MarketTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onScanImageClick: () -> Unit,
    onRefreshMarkets: () -> Unit,
    onOpenToken: (MarketToken) -> Unit,
    onOpenTokenQuery: (String) -> Unit,
    onCloseTokenDetail: () -> Unit,
    onSelectChartRange: (ChartRange) -> Unit,
    onTogglePinWidget: () -> Unit,
    onOpenSwapSheet: () -> Unit,
    onDismissSwapSheet: () -> Unit,
    onSwapAmountChange: (String) -> Unit,
    onSelectSlippage: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onOpenAlertSheet: () -> Unit,
    onDismissAlertSheet: () -> Unit,
    onSaveAlert: (AlertType, Double) -> Unit,
    onCheckAlertsNow: () -> Unit,
    onDeleteAlert: (String) -> Unit,
    onConnectWallet: () -> Unit,
    onVerifySeeker: () -> Unit,
    onRefreshPortfolio: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSelectCluster: (String) -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
) {
    if (state.showTokenDetail) {
        TokenDetailScreen(
            detail = state.activeTokenDetail,
            selectedRange = state.selectedChartRange,
            isLoading = state.isLoadingDetail,
            isPinnedWidget = state.activeTokenDetail?.token?.mint == state.pinnedWidgetMint,
            errorMessage = state.detailError,
            onBack = onCloseTokenDetail,
            onSelectRange = onSelectChartRange,
            onTogglePinWidget = onTogglePinWidget,
            onOpenSwap = onOpenSwapSheet,
            onOpenAlert = onOpenAlertSheet,
        )

        val detailToken = state.activeTokenDetail?.token
        if (state.showSwapSheet && detailToken != null) {
            SwapModalSheet(
                token = detailToken,
                solAmountText = state.swapSolAmount,
                slippageBps = state.swapSlippageBps,
                quote = state.swapQuote,
                isQuoting = state.isQuotingSwap,
                isSubmitting = state.isSubmittingSwap,
                walletConnected = state.walletAddress != null,
                statusMessage = state.swapStatus,
                errorMessage = state.swapError,
                onSolAmountChange = onSwapAmountChange,
                onSelectSlippage = onSelectSlippage,
                onExecuteSwap = onExecuteSwap,
                onDismiss = onDismissSwapSheet,
            )
        }
        if (state.showAlertSheet && detailToken != null) {
            CreateAlertModalSheet(
                token = detailToken,
                onSaveAlert = onSaveAlert,
                onDismiss = onDismissAlertSheet,
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (state.activeNavTab) {
                TrenchrTab.MARKETS -> MarketsScreen(
                    activeTab = state.activeMarketTab,
                    tokens = state.marketTokens,
                    searchQuery = state.searchQuery,
                    searchResults = state.searchResults,
                    isLoading = state.isLoadingMarkets,
                    isSearching = state.isSearching,
                    errorMessage = state.marketsError,
                    onSelectTab = onSelectMarketTab,
                    onSearchQueryChange = onSearchQueryChange,
                    onSubmitSearch = onSubmitSearch,
                    onClearSearch = onClearSearch,
                    onScanImageClick = onScanImageClick,
                    onRefresh = onRefreshMarkets,
                    onTokenClick = onOpenToken,
                )
                TrenchrTab.ALERTS -> AlertsScreen(
                    alerts = state.alerts,
                    isChecking = state.isCheckingAlerts,
                    statusNotice = state.alertsNotice,
                    onCheckNow = onCheckAlertsNow,
                    onOpenToken = onOpenTokenQuery,
                    onDeleteAlert = onDeleteAlert,
                )
                TrenchrTab.WALLET -> WalletScreen(
                    walletAddress = state.walletAddress,
                    portfolio = state.walletPortfolio,
                    skrDomain = state.skrDomain,
                    hasSgt = state.hasSgt,
                    cluster = state.cluster,
                    isBusy = state.isWalletBusy,
                    isLoadingPortfolio = state.isLoadingPortfolio,
                    statusNotice = state.walletNotice,
                    errorMessage = state.walletError,
                    onConnectWallet = onConnectWallet,
                    onVerifySeeker = onVerifySeeker,
                    onRefreshPortfolio = onRefreshPortfolio,
                    onDisconnectWallet = onDisconnectWallet,
                    onSelectCluster = onSelectCluster,
                    onHoldingClick = onHoldingClick,
                )
            }
        }

        // Custom 56dp pure monochrome bottom bar (ZERO Material 3 green pills)
        TrenchrBottomBar(
            activeTab = state.activeNavTab,
            onSelectTab = onSelectNavTab,
        )
    }
}

@Composable
fun TrenchrBottomBar(
    activeTab: TrenchrTab,
    onSelectTab: (TrenchrTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TrenchrColors.Black),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrenchrTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val tint = if (selected) TrenchrColors.White else TrenchrColors.TextMuted
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelectTab(tab) },
                        ),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (tab) {
                        TrenchrTab.MARKETS -> MarketsNavIcon(color = tint, size = 21.dp)
                        TrenchrTab.ALERTS -> AlertsNavIcon(color = tint, size = 21.dp)
                        TrenchrTab.WALLET -> WalletNavIcon(color = tint, size = 21.dp)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontFamily = GeistFamily,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = tint,
                    )
                }
            }
        }
    }
}
