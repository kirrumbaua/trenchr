package sh.kakarot.trenchr.domain

data class TriggeredAlertEvent(
    val alert: PriceAlert,
    val observedValue: Double,
    val title: String,
    val body: String,
)

object AlertEvaluator {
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
