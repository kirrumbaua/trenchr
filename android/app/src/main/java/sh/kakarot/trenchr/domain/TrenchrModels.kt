package sh.kakarot.trenchr.domain

enum class MarketTab(val apiValue: String, val label: String) {
    TRENDING("trending", "Trending"),
    VOLUME("volume", "Volume"),
    GAINERS("gainers", "Gainers"),
}

enum class ChartRange(val label: String) {
    H1("1H"),
    H24("24H"),
    D7("7D"),
    D30("30D"),
}

enum class AlertType(val label: String, val shortLabel: String) {
    TAKE_PROFIT("Take profit", "Price above"),
    STOP_LOSS("Stop loss", "Price below"),
    LIQUIDITY_DROP("Liquidity drop", "Pool below"),
}

enum class SwapSide(val label: String) {
    BUY("Buy"),
    SELL("Sell"),
}

data class ClipboardCandidate(
    val mint: String,
    val displayLabel: String,
)

data class MarketToken(
    val mint: String,
    val poolAddress: String,
    val symbol: String,
    val name: String,
    val imageUrl: String?,
    val dexName: String,
    val priceUsd: Double,
    val priceChange5m: Double?,
    val priceChange1h: Double?,
    val priceChange24h: Double?,
    val volume24hUsd: Double,
    val liquidityUsd: Double,
    val fdvUsd: Double?,
    val marketCapUsd: Double?,
    val buys24h: Int,
    val sells24h: Int,
    val buyRatio: Double,
    val sparkline: List<Double>,
    val coingeckoCoinId: String?,
    val decimals: Int,
)

data class OhlcvCandle(
    val ts: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
)

data class TopHolder(
    val rank: Int,
    val address: String,
    val label: String?,
    val percentage: Double,
    val valueUsd: Double?,
)

data class TopTrader(
    val address: String,
    val realizedPnlUsd: Double,
    val unrealizedPnlUsd: Double?,
    val totalBuyUsd: Double,
    val totalSellUsd: Double,
    val buyCount: Int,
    val sellCount: Int,
    val averageBuyPriceUsd: Double? = null,
    val stillHolding: Boolean = false,
)

enum class ExitVerdict {
    EARLY,
    MIXED,
    CROWDED,
    DANGER,
}

data class ExitLiquidityRadar(
    val verdict: ExitVerdict = ExitVerdict.MIXED,
    val headline: String = "Neutral entry — monitor live pool flow",
    val tradersAnalyzed: Int = 0,
    val winnersHoldingCount: Int = 0,
    val winnersExitedCount: Int = 0,
    val winnersAvgEntryUsd: Double? = null,
    val priceVsWinnersMultiple: Double? = null,
)

data class ContractSafety(
    val mintAuthorityActive: Boolean? = null,
    val freezeAuthorityActive: Boolean? = null,
    val lockedLiquidityPct: Double? = null,
    val poolCreatedAt: String? = null,
    val poolAgeHours: Double? = null,
    val devHoldingPct: Double? = null,
    val launchpadGraduationPct: Double? = null,
    val launchpadCompleted: Boolean? = null,
)

data class PoolTrade(
    val txHash: String,
    val timestamp: String,
    val kind: String,
    val volumeUsd: Double,
    val traderAddress: String,
)

data class TokenInsight(
    val title: String,
    val description: String,
    val postedAt: String,
    val isTokenSpecific: Boolean,
)

data class TokenDetail(
    val token: MarketToken,
    val range: ChartRange,
    val candles: List<OhlcvCandle>,
    val top10HolderPct: Double?,
    val topHolders: List<TopHolder>,
    val holderCount: Int?,
    val holderDelta7dPct: Double?,
    val topTraders: List<TopTrader>,
    val recentWhaleTrades: List<PoolTrade>,
    val insights: List<TokenInsight>,
    val gtScore: Double?,
    val exitRadar: ExitLiquidityRadar = ExitLiquidityRadar(),
    val safety: ContractSafety = ContractSafety(),
    val updatedAt: String,
)

data class SwapQuote(
    val inputMint: String,
    val outputMint: String,
    val inAmount: String,
    val outAmount: String,
    val priceImpactPct: Double,
    val slippageBps: Int,
    val routeLabels: List<String>,
    val rawQuoteJson: String,
)

data class WalletHolding(
    val mint: String,
    val symbol: String,
    val name: String,
    val imageUrl: String?,
    val balance: Double,
    val priceUsd: Double,
    val valueUsd: Double,
    val priceChange24h: Double?,
    val decimals: Int,
    val averageBuyPriceUsd: Double? = null,
    val realizedPnlUsd: Double? = null,
    val unrealizedPnlUsd: Double? = null,
)

data class WalletPortfolio(
    val address: String,
    val skrDomain: String?,
    val hasSgt: Boolean,
    val sgtMints: List<String>,
    val totalBalanceUsd: Double,
    val realizedPnlUsd: Double?,
    val unrealizedPnlUsd: Double?,
    val totalPnlUsd: Double?,
    val holdings: List<WalletHolding>,
    val updatedAt: String,
)

data class SiwsChallenge(
    val domain: String,
    val statement: String,
    val uri: String,
    val version: String,
    val chainId: String,
    val nonce: String,
    val issuedAt: String,
    val expirationTime: String,
    val token: String,
)

data class SgtVerification(
    val verified: Boolean,
    val address: String,
    val hasSgt: Boolean,
    val sgtMints: List<String>,
    val skrDomain: String?,
)

data class PriceAlert(
    val id: String,
    val mint: String,
    val symbol: String,
    val name: String,
    val imageUrl: String?,
    val type: AlertType,
    val targetValue: Double,
    val baselineValue: Double,
    val enabled: Boolean = true,
    val triggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class AlertTokenSnapshot(
    val mint: String,
    val symbol: String,
    val name: String,
    val imageUrl: String?,
    val priceUsd: Double,
    val priceChange24h: Double?,
    val liquidityUsd: Double,
)

data class WidgetWatchSnapshot(
    val mint: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val priceChange24h: Double?,
    val updatedAtMs: Long,
)
