package sh.kakarot.trenchr.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken

/**
 * Disk-backed Stale-While-Revalidate (SWR) snapshot cache for Markets tabs so
 * cold app launches and tab switches render real Solana runners in <15ms while
 * silently refreshing live CoinGecko Pro data in the background.
 */
class MarketCacheStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("trenchr_swr_cache", Context.MODE_PRIVATE)

    fun loadTab(tab: MarketTab): List<MarketToken> {
        val raw = prefs.getString("tab_${tab.apiValue}", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val sparkArr = o.optJSONArray("sparkline")
                    val spark = buildList {
                        if (sparkArr != null) {
                            for (j in 0 until sparkArr.length()) {
                                val v = sparkArr.optDouble(j, Double.NaN)
                                if (!v.isNaN()) add(v)
                            }
                        }
                    }
                    add(
                        MarketToken(
                            mint = o.getString("mint"),
                            poolAddress = o.optString("poolAddress"),
                            symbol = o.optString("symbol"),
                            name = o.optString("name"),
                            imageUrl = if (o.isNull("imageUrl")) null else o.optString("imageUrl").ifBlank { null },
                            dexName = o.optString("dexName", "Solana"),
                            priceUsd = o.optDouble("priceUsd", 0.0),
                            priceChange5m = o.optNullableDouble("priceChange5m"),
                            priceChange1h = o.optNullableDouble("priceChange1h"),
                            priceChange24h = o.optNullableDouble("priceChange24h"),
                            volume24hUsd = o.optDouble("volume24hUsd", 0.0),
                            liquidityUsd = o.optDouble("liquidityUsd", 0.0),
                            fdvUsd = o.optNullableDouble("fdvUsd"),
                            marketCapUsd = o.optNullableDouble("marketCapUsd"),
                            buys24h = o.optInt("buys24h", 0),
                            sells24h = o.optInt("sells24h", 0),
                            buyRatio = o.optDouble("buyRatio", 0.5),
                            sparkline = spark,
                            coingeckoCoinId = if (o.isNull("coingeckoCoinId")) null else o.optString("coingeckoCoinId").ifBlank { null },
                            decimals = o.optInt("decimals", 6),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveTab(tab: MarketTab, tokens: List<MarketToken>) {
        if (tokens.isEmpty()) return
        val arr = JSONArray()
        for (t in tokens) {
            arr.put(
                JSONObject().apply {
                    put("mint", t.mint)
                    put("poolAddress", t.poolAddress)
                    put("symbol", t.symbol)
                    put("name", t.name)
                    put("imageUrl", t.imageUrl)
                    put("dexName", t.dexName)
                    put("priceUsd", t.priceUsd)
                    put("priceChange5m", t.priceChange5m)
                    put("priceChange1h", t.priceChange1h)
                    put("priceChange24h", t.priceChange24h)
                    put("volume24hUsd", t.volume24hUsd)
                    put("liquidityUsd", t.liquidityUsd)
                    put("fdvUsd", t.fdvUsd)
                    put("marketCapUsd", t.marketCapUsd)
                    put("buys24h", t.buys24h)
                    put("sells24h", t.sells24h)
                    put("buyRatio", t.buyRatio)
                    put("sparkline", JSONArray(t.sparkline))
                    put("coingeckoCoinId", t.coingeckoCoinId)
                    put("decimals", t.decimals)
                }
            )
        }
        prefs.edit().putString("tab_${tab.apiValue}", arr.toString()).apply()
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN() || !v.isFinite()) null else v
    }
}
