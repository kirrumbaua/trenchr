package sh.kakarot.trenchr.domain

import java.util.Locale

enum class GuardLevel {
    SAFE,
    CAUTION,
    DANGER,
}

data class SwapGuardResult(
    val level: GuardLevel,
    val title: String,
    val reasons: List<String>,
    val requiresWarningHaptic: Boolean,
)

/**
 * Evaluates pre-swap safety across CoinGecko Onchain security flags, Exit-Liquidity Radar
 * (smart-money winner retention + entry multiple), and live Jupiter execution price impact.
 */
object SwapGuardEvaluator {
    fun evaluate(
        radar: ExitLiquidityRadar,
        safety: ContractSafety,
        quote: SwapQuote?,
    ): SwapGuardResult {
        val dangerReasons = mutableListOf<String>()
        val cautionReasons = mutableListOf<String>()

        if (safety.mintAuthorityActive == true) {
            dangerReasons.add("Mint authority is active (supply can be diluted)")
        }
        if (safety.freezeAuthorityActive == true) {
            dangerReasons.add("Freeze authority is active (wallet transfers can be locked)")
        }
        if (safety.devHoldingPct != null && safety.devHoldingPct >= 10.0) {
            cautionReasons.add(
                String.format(Locale.US, "Developer still holds %.1f%% of supply", safety.devHoldingPct)
            )
        }
        if (safety.lockedLiquidityPct != null && safety.lockedLiquidityPct < 50.0) {
            cautionReasons.add(
                String.format(Locale.US, "Only %.0f%% of pool liquidity is locked", safety.lockedLiquidityPct)
            )
        }

        if (radar.tradersAnalyzed >= 3 && radar.verdict == ExitVerdict.CROWDED) {
            val multText = radar.priceVsWinnersMultiple?.let { m ->
                when {
                    m >= 1.05 -> String.format(Locale.US, " (%.1fx above winners' avg)", m)
                    m < 0.95 -> String.format(Locale.US, " (%d%% below winners' avg)", kotlin.math.round((1.0 - m) * 100.0).toInt())
                    else -> " (near winners' avg)"
                }
            }.orEmpty()
            cautionReasons.add(
                "${radar.winnersExitedCount}/${radar.tradersAnalyzed} top winners already exited$multText"
            )
        }

        if (quote != null && quote.priceImpactPct >= 3.0) {
            cautionReasons.add(
                String.format(Locale.US, "High swap price impact (%.2f%%)", quote.priceImpactPct)
            )
        }

        return when {
            dangerReasons.isNotEmpty() -> SwapGuardResult(
                level = GuardLevel.DANGER,
                title = "Contract risk detected",
                reasons = dangerReasons + cautionReasons,
                requiresWarningHaptic = true,
            )
            cautionReasons.isNotEmpty() -> SwapGuardResult(
                level = GuardLevel.CAUTION,
                title = "Exit & slippage caution",
                reasons = cautionReasons,
                requiresWarningHaptic = true,
            )
            else -> {
                val safeLine = if (radar.tradersAnalyzed >= 3) {
                    "${radar.winnersHoldingCount}/${radar.tradersAnalyzed} top winners holding · authorities clean"
                } else {
                    "Contract authorities & execution impact look clean"
                }
                SwapGuardResult(
                    level = GuardLevel.SAFE,
                    title = "Swap Guard clear",
                    reasons = listOf(safeLine),
                    requiresWarningHaptic = false,
                )
            }
        }
    }
}
