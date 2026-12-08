package sh.kakarot.trenchr.data

import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import sh.kakarot.trenchr.BuildConfig
import sh.kakarot.trenchr.TrenchrApp
import sh.kakarot.trenchr.domain.AlertTokenSnapshot
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.ContractSafety
import sh.kakarot.trenchr.domain.ExitLiquidityRadar
import sh.kakarot.trenchr.domain.ExitVerdict
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.OhlcvCandle
import sh.kakarot.trenchr.domain.PoolTrade
import sh.kakarot.trenchr.domain.SgtVerification
import sh.kakarot.trenchr.domain.SiwsChallenge
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.domain.TokenInsight
import sh.kakarot.trenchr.domain.TopHolder
import sh.kakarot.trenchr.domain.TopTrader
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio

class TrenchrApiClient(
    private val baseUrl: String = BuildConfig.PROXY_BASE_URL.trimEnd('/'),
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = TrenchrApp.sharedHttpClient

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private suspend fun getJson(path: String): JSONObject = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val msg = runCatching { JSONObject(raw).optString("error") }
                    .getOrNull()
                    .orEmpty()
                    .ifBlank { "Request failed (${res.code})" }
                throw IOException(msg)
            }
            JSONObject(raw)
        }
    }

    private suspend fun postJson(path: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl$path")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        client.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val msg = runCatching { JSONObject(raw).optString("error") }
                    .getOrNull()
                    .orEmpty()
                    .ifBlank { "Request failed (${res.code})" }
                throw IOException(msg)
            }
            JSONObject(raw)
        }
    }

    suspend fun fetchMarkets(tab: MarketTab): List<MarketToken> {
        val obj = getJson("/api/markets?tab=${enc(tab.apiValue)}")
        return parseMarketTokens(obj.optJSONArray("tokens"))
    }

    suspend fun searchTokens(query: String): List<MarketToken> {
        val obj = getJson("/api/search?q=${enc(query)}")
        return parseMarketTokens(obj.optJSONArray("tokens"))
    }

    suspend fun fetchTokenDetail(
        query: String,
        range: ChartRange,
        poolHint: String? = null,
    ): TokenDetail {
        val poolParam = if (!poolHint.isNullOrBlank()) "&pool=${enc(poolHint)}" else ""
        val obj = getJson("/api/token?query=${enc(query)}&range=${enc(range.label)}$poolParam")
        val token = parseMarketToken(obj.getJSONObject("token"))

        val candlesArr = obj.optJSONArray("candles")
        val candles = buildList {
            if (candlesArr != null) {
                for (i in 0 until candlesArr.length()) {
                    val c = candlesArr.getJSONObject(i)
                    add(
                        OhlcvCandle(
                            ts = c.optLong("ts"),
                            open = c.optDouble("open", 0.0),
                            high = c.optDouble("high", 0.0),
                            low = c.optDouble("low", 0.0),
                            close = c.optDouble("close", 0.0),
                            volume = c.optDouble("volume", 0.0),
                        )
                    )
                }
            }
        }

        val holdersArr = obj.optJSONArray("topHolders")
        val topHolders = buildList {
            if (holdersArr != null) {
                for (i in 0 until holdersArr.length()) {
                    val h = holdersArr.getJSONObject(i)
                    add(
                        TopHolder(
                            rank = h.optInt("rank", i + 1),
                            address = h.optString("address"),
                            label = h.optStringOrNull("label"),
                            percentage = h.optDouble("percentage", 0.0),
                            valueUsd = h.optDoubleOrNull("valueUsd"),
                        )
                    )
                }
            }
        }

        val tradersArr = obj.optJSONArray("topTraders")
        val topTraders = buildList {
            if (tradersArr != null) {
                for (i in 0 until tradersArr.length()) {
                    val t = tradersArr.getJSONObject(i)
                    add(
                        TopTrader(
                            address = t.optString("address"),
                            realizedPnlUsd = t.optDouble("realizedPnlUsd", 0.0),
                            unrealizedPnlUsd = t.optDoubleOrNull("unrealizedPnlUsd"),
                            totalBuyUsd = t.optDouble("totalBuyUsd", 0.0),
                            totalSellUsd = t.optDouble("totalSellUsd", 0.0),
                            buyCount = t.optInt("buyCount", 0),
                            sellCount = t.optInt("sellCount", 0),
                            averageBuyPriceUsd = t.optDoubleOrNull("averageBuyPriceUsd"),
                            stillHolding = t.optBoolean("stillHolding", false),
                        )
                    )
                }
            }
        }

        val tradesArr = obj.optJSONArray("recentWhaleTrades")
        val recentWhaleTrades = buildList {
            if (tradesArr != null) {
                for (i in 0 until tradesArr.length()) {
                    val tr = tradesArr.getJSONObject(i)
                    add(
                        PoolTrade(
                            txHash = tr.optString("txHash"),
                            timestamp = tr.optString("timestamp"),
                            kind = tr.optString("kind", "buy"),
                            volumeUsd = tr.optDouble("volumeUsd", 0.0),
                            traderAddress = tr.optString("traderAddress"),
                        )
                    )
                }
            }
        }

        val insightsArr = obj.optJSONArray("insights")
        val insights = buildList {
            if (insightsArr != null) {
                for (i in 0 until insightsArr.length()) {
                    val ins = insightsArr.getJSONObject(i)
                    add(
                        TokenInsight(
                            title = ins.optString("title"),
                            description = ins.optString("description"),
                            postedAt = ins.optString("postedAt"),
                            isTokenSpecific = ins.optBoolean("isTokenSpecific", false),
                        )
                    )
                }
            }
        }

        val radarObj = obj.optJSONObject("exitRadar")
        val exitRadar = if (radarObj != null) {
            val verdict = runCatching {
                ExitVerdict.valueOf(radarObj.optString("verdict", "MIXED").uppercase())
            }.getOrDefault(ExitVerdict.MIXED)
            ExitLiquidityRadar(
                verdict = verdict,
                headline = radarObj.optString("headline", "Neutral entry — monitor live pool flow"),
                tradersAnalyzed = radarObj.optInt("tradersAnalyzed", 0),
                winnersHoldingCount = radarObj.optInt("winnersHoldingCount", 0),
                winnersExitedCount = radarObj.optInt("winnersExitedCount", 0),
                winnersAvgEntryUsd = radarObj.optDoubleOrNull("winnersAvgEntryUsd"),
                priceVsWinnersMultiple = radarObj.optDoubleOrNull("priceVsWinnersMultiple"),
            )
        } else {
            ExitLiquidityRadar()
        }

        val safetyObj = obj.optJSONObject("safety")
        val safety = if (safetyObj != null) {
            ContractSafety(
                mintAuthorityActive = safetyObj.optBooleanOrNull("mintAuthorityActive"),
                freezeAuthorityActive = safetyObj.optBooleanOrNull("freezeAuthorityActive"),
                lockedLiquidityPct = safetyObj.optDoubleOrNull("lockedLiquidityPct"),
                poolCreatedAt = safetyObj.optStringOrNull("poolCreatedAt"),
                poolAgeHours = safetyObj.optDoubleOrNull("poolAgeHours"),
                devHoldingPct = safetyObj.optDoubleOrNull("devHoldingPct"),
                launchpadGraduationPct = safetyObj.optDoubleOrNull("launchpadGraduationPct"),
                launchpadCompleted = safetyObj.optBooleanOrNull("launchpadCompleted"),
            )
        } else {
            ContractSafety()
        }

        return TokenDetail(
            token = token,
            range = range,
            candles = candles,
            top10HolderPct = obj.optDoubleOrNull("top10HolderPct"),
            topHolders = topHolders,
            holderCount = obj.optIntOrNull("holderCount"),
            holderDelta7dPct = obj.optDoubleOrNull("holderDelta7dPct"),
            topTraders = topTraders,
            recentWhaleTrades = recentWhaleTrades,
            insights = insights,
            gtScore = obj.optDoubleOrNull("gtScore"),
            exitRadar = exitRadar,
            safety = safety,
            updatedAt = obj.optString("updatedAt"),
        )
    }

    suspend fun fetchSwapQuote(
        inputMint: String,
        outputMint: String,
        amountBaseUnits: String,
        slippageBps: Int,
    ): SwapQuote {
        val obj = getJson(
            "/api/swap/quote?inputMint=${enc(inputMint)}&outputMint=${enc(outputMint)}&amount=${enc(amountBaseUnits)}&slippageBps=$slippageBps"
        )
        val labelsArr = obj.optJSONArray("routeLabels")
        val routeLabels = buildList {
            if (labelsArr != null) {
                for (i in 0 until labelsArr.length()) {
                    add(labelsArr.optString(i))
                }
            }
        }
        return SwapQuote(
            inputMint = obj.optString("inputMint", inputMint),
            outputMint = obj.optString("outputMint", outputMint),
            inAmount = obj.optString("inAmount", amountBaseUnits),
            outAmount = obj.optString("outAmount", "0"),
            priceImpactPct = obj.optDouble("priceImpactPct", 0.0),
            slippageBps = obj.optInt("slippageBps", slippageBps),
            routeLabels = routeLabels,
            rawQuoteJson = obj.getJSONObject("rawQuote").toString(),
        )
    }

    suspend fun buildSwapTransaction(
        rawQuoteJson: String,
        userPublicKey: String,
    ): String {
        val body = JSONObject().apply {
            put("quoteResponse", JSONObject(rawQuoteJson))
            put("userPublicKey", userPublicKey)
        }
        val obj = postJson("/api/swap/build", body)
        return obj.getString("swapTransaction")
    }

    suspend fun fetchWalletPortfolio(address: String): WalletPortfolio {
        val obj = getJson("/api/wallet?address=${enc(address)}")
        val holdingsArr = obj.optJSONArray("holdings")
        val holdings = buildList {
            if (holdingsArr != null) {
                for (i in 0 until holdingsArr.length()) {
                    val h = holdingsArr.getJSONObject(i)
                    add(
                        WalletHolding(
                            mint = h.optString("mint"),
                            symbol = h.optString("symbol"),
                            name = h.optString("name"),
                            imageUrl = h.optStringOrNull("imageUrl"),
                            balance = h.optDouble("balance", 0.0),
                            priceUsd = h.optDouble("priceUsd", 0.0),
                            valueUsd = h.optDouble("valueUsd", 0.0),
                            priceChange24h = h.optDoubleOrNull("priceChange24h"),
                            decimals = h.optInt("decimals", 6),
                            averageBuyPriceUsd = h.optDoubleOrNull("averageBuyPriceUsd"),
                            realizedPnlUsd = h.optDoubleOrNull("realizedPnlUsd"),
                            unrealizedPnlUsd = h.optDoubleOrNull("unrealizedPnlUsd"),
                        )
                    )
                }
            }
        }
        val sgtArr = obj.optJSONArray("sgtMints")
        val sgtMints = buildList {
            if (sgtArr != null) {
                for (i in 0 until sgtArr.length()) add(sgtArr.optString(i))
            }
        }
        return WalletPortfolio(
            address = obj.optString("address", address),
            skrDomain = obj.optStringOrNull("skrDomain"),
            hasSgt = obj.optBoolean("hasSgt", false),
            sgtMints = sgtMints,
            totalBalanceUsd = obj.optDouble("totalBalanceUsd", 0.0),
            realizedPnlUsd = obj.optDoubleOrNull("realizedPnlUsd"),
            unrealizedPnlUsd = obj.optDoubleOrNull("unrealizedPnlUsd"),
            totalPnlUsd = obj.optDoubleOrNull("totalPnlUsd"),
            holdings = holdings,
            updatedAt = obj.optString("updatedAt"),
        )
    }

    suspend fun checkAlertSnapshots(mints: List<String>): Map<String, AlertTokenSnapshot> {
        if (mints.isEmpty()) return emptyMap()
        val body = JSONObject().put("mints", JSONArray(mints))
        val obj = postJson("/api/alerts/check", body)
        val tokensObj = obj.optJSONObject("tokens") ?: return emptyMap()
        val out = mutableMapOf<String, AlertTokenSnapshot>()
        val keys = tokensObj.keys()
        while (keys.hasNext()) {
            val mint = keys.next()
            val t = tokensObj.getJSONObject(mint)
            out[mint] = AlertTokenSnapshot(
                mint = t.optString("mint", mint),
                symbol = t.optString("symbol"),
                name = t.optString("name"),
                imageUrl = t.optStringOrNull("imageUrl"),
                priceUsd = t.optDouble("priceUsd", 0.0),
                priceChange24h = t.optDoubleOrNull("priceChange24h"),
                liquidityUsd = t.optDouble("liquidityUsd", 0.0),
            )
        }
        return out
    }

    suspend fun requestSiwsChallenge(): SiwsChallenge {
        val obj = postJson("/api/siws/nonce", JSONObject())
        val p = obj.getJSONObject("payload")
        return SiwsChallenge(
            domain = p.getString("domain"),
            statement = p.getString("statement"),
            uri = p.getString("uri"),
            version = p.getString("version"),
            chainId = p.getString("chainId"),
            nonce = p.getString("nonce"),
            issuedAt = p.getString("issuedAt"),
            expirationTime = p.getString("expirationTime"),
            token = obj.getString("token"),
        )
    }

    suspend fun verifySiwsAndSgt(
        address: String,
        nonce: String,
        token: String,
        signature: ByteArray,
        signedMessage: ByteArray,
    ): SgtVerification {
        val sigArr = JSONArray().apply { signature.forEach { put(it.toInt() and 0xFF) } }
        val msgArr = JSONArray().apply { signedMessage.forEach { put(it.toInt() and 0xFF) } }
        val body = JSONObject().apply {
            put("address", address)
            put("nonce", nonce)
            put("token", token)
            put("signature", sigArr)
            put("signedMessage", msgArr)
        }
        val obj = postJson("/api/siws/verify", body)
        val sgtArr = obj.optJSONArray("sgtMints")
        val mints = buildList {
            if (sgtArr != null) {
                for (i in 0 until sgtArr.length()) add(sgtArr.optString(i))
            }
        }
        return SgtVerification(
            verified = obj.optBoolean("verified", false),
            address = obj.optString("address", address),
            hasSgt = obj.optBoolean("hasSgt", false),
            sgtMints = mints,
            skrDomain = obj.optStringOrNull("skrDomain"),
        )
    }

    private fun parseMarketTokens(arr: JSONArray?): List<MarketToken> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                add(parseMarketToken(arr.getJSONObject(i)))
            }
        }
    }

    private fun parseMarketToken(obj: JSONObject): MarketToken {
        val sparkArr = obj.optJSONArray("sparkline")
        val spark = buildList {
            if (sparkArr != null) {
                for (i in 0 until sparkArr.length()) {
                    val v = sparkArr.optDouble(i, Double.NaN)
                    if (!v.isNaN()) add(v)
                }
            }
        }
        return MarketToken(
            mint = obj.optString("mint"),
            poolAddress = obj.optString("poolAddress"),
            symbol = obj.optString("symbol"),
            name = obj.optString("name"),
            imageUrl = obj.optStringOrNull("imageUrl"),
            dexName = obj.optString("dexName", "Solana"),
            priceUsd = obj.optDouble("priceUsd", 0.0),
            priceChange5m = obj.optDoubleOrNull("priceChange5m"),
            priceChange1h = obj.optDoubleOrNull("priceChange1h"),
            priceChange24h = obj.optDoubleOrNull("priceChange24h"),
            volume24hUsd = obj.optDouble("volume24hUsd", 0.0),
            liquidityUsd = obj.optDouble("liquidityUsd", 0.0),
            fdvUsd = obj.optDoubleOrNull("fdvUsd"),
            marketCapUsd = obj.optDoubleOrNull("marketCapUsd"),
            buys24h = obj.optInt("buys24h", 0),
            sells24h = obj.optInt("sells24h", 0),
            buyRatio = obj.optDouble("buyRatio", 0.5),
            sparkline = spark,
            coingeckoCoinId = obj.optStringOrNull("coingeckoCoinId"),
            decimals = obj.optInt("decimals", 6),
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key).trim()
        return v.ifEmpty { null }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN() || !v.isFinite()) null else v
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getInt(key) }.getOrNull()
    }

    private fun JSONObject.optBooleanOrNull(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getBoolean(key) }.getOrNull()
    }
}
