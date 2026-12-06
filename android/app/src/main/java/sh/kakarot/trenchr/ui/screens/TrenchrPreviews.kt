package sh.kakarot.trenchr.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import sh.kakarot.trenchr.TrenchrTab
import sh.kakarot.trenchr.TrenchrUiState
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.OhlcvCandle
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.domain.TokenInsight
import sh.kakarot.trenchr.domain.TopTrader
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.ui.theme.TrenchrTheme

private val sampleTokens = listOf(
    MarketToken(
        mint = "Dfh5DzRgSvvCFDoYc2ciTkMrbDfRKybA4SoFbPmApump",
        poolAddress = "pool1",
        symbol = "PIPPIN",
        name = "Pippin",
        imageUrl = null,
        dexName = "Raydium",
        priceUsd = 0.2418,
        priceChange5m = 2.1,
        priceChange1h = 8.42,
        priceChange24h = 34.18,
        volume24hUsd = 18_400_000.0,
        liquidityUsd = 4_250_000.0,
        fdvUsd = 241_800_000.0,
        marketCapUsd = 241_800_000.0,
        buys24h = 4820,
        sells24h = 2640,
        buyRatio = 0.65,
        sparkline = listOf(0.18, 0.19, 0.185, 0.21, 0.225, 0.238, 0.2418),
        coingeckoCoinId = "pippin",
        decimals = 6,
    ),
    MarketToken(
        mint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
        poolAddress = "pool2",
        symbol = "BONK",
        name = "Bonk",
        imageUrl = null,
        dexName = "Orca",
        priceUsd = 0.000001843,
        priceChange5m = 0.4,
        priceChange1h = 3.12,
        priceChange24h = 14.52,
        volume24hUsd = 9_620_000.0,
        liquidityUsd = 1_314_000.0,
        fdvUsd = 162_200_000.0,
        marketCapUsd = 162_200_000.0,
        buys24h = 3190,
        sells24h = 2110,
        buyRatio = 0.60,
        sparkline = listOf(0.00000161, 0.00000165, 0.00000171, 0.00000169, 0.00000179, 0.00000184),
        coingeckoCoinId = "bonk",
        decimals = 5,
    ),
    MarketToken(
        mint = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
        poolAddress = "pool3",
        symbol = "JUP",
        name = "Jupiter",
        imageUrl = null,
        dexName = "Meteora",
        priceUsd = 0.4820,
        priceChange5m = -0.3,
        priceChange1h = -1.24,
        priceChange24h = -4.18,
        volume24hUsd = 14_200_000.0,
        liquidityUsd = 6_840_000.0,
        fdvUsd = 4_820_000_000.0,
        marketCapUsd = 1_310_000_000.0,
        buys24h = 1950,
        sells24h = 2480,
        buyRatio = 0.44,
        sparkline = listOf(0.504, 0.498, 0.501, 0.492, 0.487, 0.482),
        coingeckoCoinId = "jupiter-exchange-solana",
        decimals = 6,
    ),
    MarketToken(
        mint = "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm",
        poolAddress = "pool4",
        symbol = "WIF",
        name = "dogwifhat",
        imageUrl = null,
        dexName = "Raydium",
        priceUsd = 0.7425,
        priceChange5m = 1.1,
        priceChange1h = 4.08,
        priceChange24h = 9.65,
        volume24hUsd = 11_800_000.0,
        liquidityUsd = 3_920_000.0,
        fdvUsd = 742_500_000.0,
        marketCapUsd = 742_500_000.0,
        buys24h = 2780,
        sells24h = 1920,
        buyRatio = 0.59,
        sparkline = listOf(0.677, 0.690, 0.684, 0.710, 0.728, 0.7425),
        coingeckoCoinId = "dogwifcoin",
        decimals = 6,
    ),
)

private val sampleCandles = List(32) { i ->
    val base = 0.18 + i * 0.0021 + kotlin.math.sin(i * 0.45) * 0.009
    OhlcvCandle(
        ts = 1796520000L + i * 1800L,
        open = base * 0.99,
        high = base * 1.02,
        low = base * 0.98,
        close = base,
        volume = 180_000.0,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 393, heightDp = 852)
@Composable
fun MarketsScreenPreview() {
    TrenchrTheme {
        TrenchrAppScaffold(
            state = TrenchrUiState(
                activeNavTab = TrenchrTab.MARKETS,
                activeMarketTab = MarketTab.TRENDING,
                marketTokens = sampleTokens,
            ),
            onSelectNavTab = {},
            onSelectMarketTab = {},
            onSearchQueryChange = {},
            onSubmitSearch = {},
            onClearSearch = {},
            onScanImageClick = {},
            onRefreshMarkets = {},
            onOpenToken = {},
            onOpenTokenQuery = {},
            onCloseTokenDetail = {},
            onSelectChartRange = {},
            onTogglePinWidget = {},
            onOpenSwapSheet = {},
            onDismissSwapSheet = {},
            onSwapAmountChange = {},
            onSelectSlippage = {},
            onExecuteSwap = {},
            onOpenAlertSheet = {},
            onDismissAlertSheet = {},
            onSaveAlert = { _, _ -> },
            onCheckAlertsNow = {},
            onDeleteAlert = {},
            onConnectWallet = {},
            onVerifySeeker = {},
            onRefreshPortfolio = {},
            onDisconnectWallet = {},
            onSelectCluster = {},
            onHoldingClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 393, heightDp = 852)
@Composable
fun TokenDetailScreenPreview() {
    TrenchrTheme {
        TokenDetailScreen(
            detail = TokenDetail(
                token = sampleTokens[0],
                range = ChartRange.H24,
                candles = sampleCandles,
                top10HolderPct = 28.4,
                topHolders = emptyList(),
                holderCount = 48_920,
                holderDelta7dPct = 6.4,
                topTraders = listOf(
                    TopTrader("9PHm2cYU8DhwBrbRsqqAjhW9uXVrNR1RaLsvo9oGVeaq", 142_800.0, 24_000.0, 88_000.0, 230_800.0, 14, 21),
                    TopTrader("EmDewJpfQaxWqxthX1FUyBCCPNGt8Ac5ek4M4pnGTgxC", 68_400.0, null, 41_200.0, 109_600.0, 8, 12),
                ),
                recentWhaleTrades = emptyList(),
                insights = listOf(
                    TokenInsight(
                        title = "Solana DEX spot volume climbs 14% intraday",
                        description = "Active memecoin pools on Raydium and Meteora led Solana order flow over the past 24 hours.",
                        postedAt = "2026-12-06T12:00:00Z",
                        isTokenSpecific = false,
                    ),
                ),
                gtScore = 88.0,
                updatedAt = "2026-12-06T13:55:00Z",
            ),
            selectedRange = ChartRange.H24,
            isLoading = false,
            isPinnedWidget = true,
            errorMessage = null,
            onBack = {},
            onSelectRange = {},
            onTogglePinWidget = {},
            onOpenSwap = {},
            onOpenAlert = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 393, heightDp = 520)
@Composable
fun SwapSheetPreview() {
    TrenchrTheme {
        SwapSheetBody(
            token = sampleTokens[1],
            solAmountText = "0.5",
            slippageBps = 50,
            quote = SwapQuote(
                inputMint = "So11111111111111111111111111111111111111112",
                outputMint = sampleTokens[1].mint,
                inAmount = "500000000",
                outAmount = "1634000000000",
                priceImpactPct = 0.18,
                slippageBps = 50,
                routeLabels = listOf("Raydium", "Orca"),
                rawQuoteJson = "{}",
            ),
            isQuoting = false,
            isSubmitting = false,
            walletConnected = true,
            statusMessage = null,
            errorMessage = null,
            onSolAmountChange = {},
            onSelectSlippage = {},
            onExecuteSwap = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 393, heightDp = 852)
@Composable
fun AlertsScreenPreview() {
    TrenchrTheme {
        TrenchrAppScaffold(
            state = TrenchrUiState(
                activeNavTab = TrenchrTab.ALERTS,
                alerts = listOf(
                    PriceAlert(
                        id = "a1",
                        mint = sampleTokens[0].mint,
                        symbol = "PIPPIN",
                        name = "Pippin",
                        imageUrl = null,
                        type = AlertType.TAKE_PROFIT,
                        targetValue = 0.30,
                        baselineValue = 0.2418,
                    ),
                    PriceAlert(
                        id = "a2",
                        mint = sampleTokens[1].mint,
                        symbol = "BONK",
                        name = "Bonk",
                        imageUrl = null,
                        type = AlertType.LIQUIDITY_DROP,
                        targetValue = 900_000.0,
                        baselineValue = 1_314_000.0,
                    ),
                ),
            ),
            onSelectNavTab = {},
            onSelectMarketTab = {},
            onSearchQueryChange = {},
            onSubmitSearch = {},
            onClearSearch = {},
            onScanImageClick = {},
            onRefreshMarkets = {},
            onOpenToken = {},
            onOpenTokenQuery = {},
            onCloseTokenDetail = {},
            onSelectChartRange = {},
            onTogglePinWidget = {},
            onOpenSwapSheet = {},
            onDismissSwapSheet = {},
            onSwapAmountChange = {},
            onSelectSlippage = {},
            onExecuteSwap = {},
            onOpenAlertSheet = {},
            onDismissAlertSheet = {},
            onSaveAlert = { _, _ -> },
            onCheckAlertsNow = {},
            onDeleteAlert = {},
            onConnectWallet = {},
            onVerifySeeker = {},
            onRefreshPortfolio = {},
            onDisconnectWallet = {},
            onSelectCluster = {},
            onHoldingClick = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, widthDp = 393, heightDp = 852)
@Composable
fun WalletConnectedPreview() {
    TrenchrTheme {
        TrenchrAppScaffold(
            state = TrenchrUiState(
                activeNavTab = TrenchrTab.WALLET,
                walletAddress = "LdXY1E9bryYGu178L9Pgv6YMUzWriUfC3oWiHB8ZnVK",
                skrDomain = "kakarot.skr",
                hasSgt = true,
                walletPortfolio = WalletPortfolio(
                    address = "LdXY1E9bryYGu178L9Pgv6YMUzWriUfC3oWiHB8ZnVK",
                    skrDomain = "kakarot.skr",
                    hasSgt = true,
                    sgtMints = listOf("sgt1"),
                    totalBalanceUsd = 14_820.45,
                    realizedPnlUsd = 3_410.20,
                    unrealizedPnlUsd = 892.15,
                    totalPnlUsd = 4_302.35,
                    holdings = listOf(
                        WalletHolding("So11111111111111111111111111111111111111112", "SOL", "Solana", null, 142.5, 60.12, 8567.10, 4.82, 9),
                        WalletHolding(sampleTokens[0].mint, "PIPPIN", "Pippin", null, 18500.0, 0.2418, 4473.30, 34.18, 6),
                        WalletHolding(sampleTokens[1].mint, "BONK", "Bonk", null, 965_000_000.0, 0.000001843, 1780.05, 14.52, 5),
                    ),
                    updatedAt = "2026-12-06T13:55:00Z",
                ),
            ),
            onSelectNavTab = {},
            onSelectMarketTab = {},
            onSearchQueryChange = {},
            onSubmitSearch = {},
            onClearSearch = {},
            onScanImageClick = {},
            onRefreshMarkets = {},
            onOpenToken = {},
            onOpenTokenQuery = {},
            onCloseTokenDetail = {},
            onSelectChartRange = {},
            onTogglePinWidget = {},
            onOpenSwapSheet = {},
            onDismissSwapSheet = {},
            onSwapAmountChange = {},
            onSelectSlippage = {},
            onExecuteSwap = {},
            onOpenAlertSheet = {},
            onDismissAlertSheet = {},
            onSaveAlert = { _, _ -> },
            onCheckAlertsNow = {},
            onDeleteAlert = {},
            onConnectWallet = {},
            onVerifySeeker = {},
            onRefreshPortfolio = {},
            onDisconnectWallet = {},
            onSelectCluster = {},
            onHoldingClick = {},
        )
    }
}
