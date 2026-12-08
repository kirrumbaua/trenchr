package sh.kakarot.trenchr.domain

import java.util.UUID

data class TriggeredAlertEvent(
    val alert: PriceAlert,
    val observedValue: Double,
    val title: String,
    val body: String,
)

object AlertEvaluator {
    const val STANDARD_MAX_ALERTS = 3

    /**
     * Real Seeker Genesis Token (SGT) utility: verified Seeker owners unlock unlimited
     * background Exit-Guard & custom alert slots; standard users get up to 3 active slots.
     */
    fun canAddAlerts(
        existingActiveCount: Int,
        incomingCount: Int,
        hasSgt: Boolean,
    ): Boolean {
        if (hasSgt) return true
        return existingActiveCount + incomingCount <= STANDARD_MAX_ALERTS
    }

    /** Returns null when unlimited (Seeker SGT verified), else remaining standard alert slots. */
    fun remainingSlots(existingActiveCount: Int, hasSgt: Boolean): Int? {
        if (hasSgt) return null
        return (STANDARD_MAX_ALERTS - existingActiveCount).coerceAtLeast(0)
    }

    /**
     * Builds the 1-Tap AFK Exit Guard bundle:
     * +50% Take Profit, -20% Stop Loss, and -25% Pool Liquidity Rug Guard.
     */
    fun buildExitGuardAlerts(token: MarketToken): List<PriceAlert> {
        val list = mutableListOf<PriceAlert>()
        if (token.priceUsd > 0.0) {
            list.add(
                PriceAlert(
                    id = UUID.randomUUID().toString(),
                    mint = token.mint,
                    symbol = token.symbol,
                    name = token.name,
                    imageUrl = token.imageUrl,
                    type = AlertType.TAKE_PROFIT,
                    targetValue = token.priceUsd * 1.50,
                    baselineValue = token.priceUsd,
                )
            )
            list.add(
                PriceAlert(
                    id = UUID.randomUUID().toString(),
                    mint = token.mint,
                    symbol = token.symbol,
                    name = token.name,
                    imageUrl = token.imageUrl,
                    type = AlertType.STOP_LOSS,
                    targetValue = token.priceUsd * 0.80,
                    baselineValue = token.priceUsd,
                )
            )
        }
        if (token.liquidityUsd > 0.0) {
            list.add(
                PriceAlert(
                    id = UUID.randomUUID().toString(),
                    mint = token.mint,
                    symbol = token.symbol,
                    name = token.name,
                    imageUrl = token.imageUrl,
                    type = AlertType.LIQUIDITY_DROP,
                    targetValue = (token.liquidityUsd * 0.75).coerceAtLeast(1_000.0),
                    baselineValue = token.liquidityUsd,
                )
            )
        }
        return list
    }

    fun evaluate(
        alerts: List<PriceAlert>,
        snapshots: Map<String, AlertTokenSnapshot>,
    ): List<TriggeredAlertEvent> {
        val triggered = mutableListOf<TriggeredAlertEvent>()
        for (alert in alerts) {
            if (!alert.enabled || alert.triggeredAt != null) continue
            val snap = snapshots[alert.mint] ?: continue

            when (alert.type) {
                AlertType.TAKE_PROFIT -> {
                    if (snap.priceUsd > 0.0 && snap.priceUsd >= alert.targetValue) {
                        triggered.add(
                            TriggeredAlertEvent(
                                alert = alert,
                                observedValue = snap.priceUsd,
                                title = "${alert.symbol} hit take profit",
                                body = "Now ${Formatters.formatPriceUsd(snap.priceUsd)} (target ${Formatters.formatPriceUsd(alert.targetValue)}). Tap to swap.",
                            )
                        )
                    }
                }
                AlertType.STOP_LOSS -> {
                    if (snap.priceUsd > 0.0 && snap.priceUsd <= alert.targetValue) {
                        triggered.add(
                            TriggeredAlertEvent(
                                alert = alert,
                                observedValue = snap.priceUsd,
                                title = "${alert.symbol} hit stop loss",
                                body = "Dropped to ${Formatters.formatPriceUsd(snap.priceUsd)} (floor ${Formatters.formatPriceUsd(alert.targetValue)}). Tap to swap.",
                            )
                        )
                    }
                }
                AlertType.LIQUIDITY_DROP -> {
                    if (snap.liquidityUsd > 0.0 && snap.liquidityUsd <= alert.targetValue) {
                        triggered.add(
                            TriggeredAlertEvent(
                                alert = alert,
                                observedValue = snap.liquidityUsd,
                                title = "${alert.symbol} liquidity alert",
                                body = "Pool depth fell to ${Formatters.formatCompactUsd(snap.liquidityUsd)} (floor ${Formatters.formatCompactUsd(alert.targetValue)}). Tap to review.",
                            )
                        )
                    }
                }
            }
        }
        return triggered
    }
}
