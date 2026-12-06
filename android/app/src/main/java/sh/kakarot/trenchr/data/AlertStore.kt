package sh.kakarot.trenchr.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.WidgetWatchSnapshot

class AlertStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("trenchr_store", Context.MODE_PRIVATE)

    fun loadAlerts(): List<PriceAlert> {
        val raw = prefs.getString(KEY_ALERTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PriceAlert(
                            id = o.getString("id"),
                            mint = o.getString("mint"),
                            symbol = o.getString("symbol"),
                            name = o.optString("name", o.getString("symbol")),
                            imageUrl = if (o.isNull("imageUrl")) null else o.optString("imageUrl").ifBlank { null },
                            type = runCatching { AlertType.valueOf(o.getString("type")) }.getOrDefault(AlertType.TAKE_PROFIT),
                            targetValue = o.optDouble("targetValue", 0.0),
                            baselineValue = o.optDouble("baselineValue", 0.0),
                            enabled = o.optBoolean("enabled", true),
                            triggeredAt = if (o.has("triggeredAt") && !o.isNull("triggeredAt")) o.getLong("triggeredAt") else null,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAlerts(alerts: List<PriceAlert>) {
        val arr = JSONArray()
        for (a in alerts) {
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("mint", a.mint)
                    put("symbol", a.symbol)
                    put("name", a.name)
                    put("imageUrl", a.imageUrl)
                    put("type", a.type.name)
                    put("targetValue", a.targetValue)
                    put("baselineValue", a.baselineValue)
                    put("enabled", a.enabled)
                    put("triggeredAt", a.triggeredAt)
                    put("createdAt", a.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_ALERTS, arr.toString()).apply()
    }

    fun loadWidgetSnapshot(): WidgetWatchSnapshot? {
        val raw = prefs.getString(KEY_WIDGET, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            WidgetWatchSnapshot(
                mint = o.getString("mint"),
                symbol = o.getString("symbol"),
                name = o.optString("name", o.getString("symbol")),
                priceUsd = o.optDouble("priceUsd", 0.0),
                priceChange24h = if (o.has("priceChange24h") && !o.isNull("priceChange24h")) {
                    o.optDouble("priceChange24h")
                } else {
                    null
                },
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
            )
        }.getOrNull()
    }

    fun saveWidgetSnapshot(snapshot: WidgetWatchSnapshot) {
        val o = JSONObject().apply {
            put("mint", snapshot.mint)
            put("symbol", snapshot.symbol)
            put("name", snapshot.name)
            put("priceUsd", snapshot.priceUsd)
            put("priceChange24h", snapshot.priceChange24h)
            put("updatedAtMs", snapshot.updatedAtMs)
        }
        prefs.edit().putString(KEY_WIDGET, o.toString()).apply()
    }

    companion object {
        private const val KEY_ALERTS = "price_alerts_v1"
        private const val KEY_WIDGET = "widget_watch_v1"
    }
}
