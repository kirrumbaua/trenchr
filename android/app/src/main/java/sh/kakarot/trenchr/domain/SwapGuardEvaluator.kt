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
 * Evaluates pre-swap safety across CoinGecko Onchain security flags, top-trader retention,
 * thin-volume / thin-liquidity anomalies, and live Jupiter execution price impact.
 */
object SwapGuardEvaluator {
    /**
     * Flags pools with suspiciously thin 24h volume (for example $1.6K volume on a $47B FDV token,
     * or volume under $10K / under 2% of pool liquidity) so the UI never displays false-green checks.
     */
    fun isThinVolume(token: MarketToken): Boolean {
        val vol = token.volume24hUsd
        if (!vol.isFinite() || vol < 10_000.0) return true
        val fdv = token.fdvUsd ?: token.marketCapUsd
        if (fdv != null && fdv >= 1_000_000.0 && (vol / fdv) < 0.001) return true
        if (token.liquidityUsd >= 50_000.0 && vol < token.liquidityUsd * 0.02) return true
        return false
    }

    fun evaluate(
        radar: ExitLiquidityRadar,
        safety: ContractSafety,
        quote: SwapQuote?,
        token: MarketToken? = null,
    ): SwapGuardResult {
        val dangerReasons = mutableListOf<String>()
        val cautionReasons = mutableListOf<String>()

        if (safety.mintAuthorityActive == true) {
            dangerReasons.add("Mint authority is active (supply can be inflated)")
        }
        if (safety.freezeAuthorityActive == true) {
            dangerReasons.add("Freeze authority is active (transfers can be locked)")
        }

        if (token != null) {
            if (isThinVolume(token)) {
                val fdv = token.fdvUsd ?: token.marketCapUsd
                val volStr = Formatters.formatCompactUsd(token.volume24hUsd)
                if (fdv != null && fdv >= 10_000_000.0 && token.volume24hUsd < 10_000.0) {
                    dangerReasons.add(
                        "Thin volume ($volStr 24h vs ${Formatters.formatCompactUsd(fdv)} FDV)"
                    )
                } else {
                    cautionReasons.add("Thin 24h volume ($volStr)")
                }
            }
            if (token.liquidityUsd in 1.0..25_000.0) {
                cautionReasons.add("Thin pool liquidity (${Formatters.formatCompactUsd(token.liquidityUsd)})")
            }
        }

        if (safety.devHoldingPct != null && safety.devHoldingPct >= 10.0) {
            cautionReasons.add(
                String.format(Locale.US, "Creator holds %.1f%% of supply", safety.devHoldingPct)
            )
        }
        if (safety.lockedLiquidityPct != null && safety.lockedLiquidityPct < 50.0) {
            cautionReasons.add(
                String.format(Locale.US, "Only %.0f%% of pool liquidity is locked", safety.lockedLiquidityPct)
            )
        }

        if (radar.tradersAnalyzed >= 3 && radar.verdict == ExitVerdict.CROWDED) {
            cautionReasons.add(
                "${radar.winnersExitedCount} of ${radar.tradersAnalyzed} top traders already exited"
            )
        }

        if (quote != null && quote.priceImpactPct >= 3.0) {
            cautionReasons.add(
                String.format(Locale.US, "High price impact (%.2f%%)", quote.priceImpactPct)
            )
        }

        return when {
            dangerReasons.isNotEmpty() -> SwapGuardResult(
                level = GuardLevel.DANGER,
                title = "High risk detected",
                reasons = dangerReasons + cautionReasons,
                requiresWarningHaptic = true,
            )
            cautionReasons.isNotEmpty() -> SwapGuardResult(
                level = GuardLevel.CAUTION,
                title = "Trade caution",
                reasons = cautionReasons,
                requiresWarningHaptic = true,
            )
            else -> {
                val safeLine = if (radar.tradersAnalyzed >= 3) {
                    "${radar.winnersHoldingCount} of ${radar.tradersAnalyzed} top traders holding, mint & freeze off"
                } else {
                    "Contract and price impact look clean"
                }
                SwapGuardResult(
                    level = GuardLevel.SAFE,
                    title = "Checks clear",
                    reasons = listOf(safeLine),
                    requiresWarningHaptic = false,
                )
            }
        }
    }
}
