package sh.kakarot.trenchr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertTokenSnapshot
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.ShareExtractor
import sh.kakarot.trenchr.util.TrenchrMwaLink

class TrenchrUnitTest {

    @Test
    fun formatsMicroPricesWithExactSignificantDigits() {
        assertEquals("$0.0\u20851843", Formatters.formatPriceUsd(0.000001843))
        assertEquals("$0.001843", Formatters.formatPriceUsd(0.001843))
        assertEquals("$0.2418", Formatters.formatPriceUsd(0.2418))
        assertEquals("$60.13", Formatters.formatPriceUsd(60.13))
        assertEquals("$1,420.50", Formatters.formatPriceUsd(1420.50))
    }

    @Test
    fun formatsSwapOutputsAndCompactUsd() {
        assertEquals("$536.8K", Formatters.formatCompactUsd(536_800.0))
        assertEquals("$4.25M", Formatters.formatCompactUsd(4_250_000.0))
        assertEquals("+14.52%", Formatters.formatSignedPercent(14.52))
        assertEquals("-3.10%", Formatters.formatSignedPercent(-3.1))
        assertEquals("3.27M", Formatters.formatSwapOutput("326800000000", 5))
    }

    @Test
    fun silentlyExtractsTokensFromScreenshotsLinksAndPosts() {
        assertEquals(
            "Dfh5DzRgSvvCFDoYc2ciTkMrbDfRKybA4SoFbPmApump",
            ShareExtractor.extractTokenQuery(
                "Check this runner https://dexscreener.com/solana/Dfh5DzRgSvvCFDoYc2ciTkMrbDfRKybA4SoFbPmApump"
            )
        )
        assertEquals(
            "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            ShareExtractor.extractTokenQuery(
                "CA: DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263 sending hard"
            )
        )
        assertEquals(
            "BONK",
            ShareExtractor.extractTokenQuery("Chart breakout on \$BONK right now")
        )
        assertEquals(
            "WIF",
            ShareExtractor.extractTokenQuery("WIF / SOL Raydium 15m chart")
        )
    }

    @Test
    fun detectsClipboardSolanaMintStrictlyWithoutFalsePositives() {
        val fromCa = ShareExtractor.extractClipboardMint("Dfh5DzRgSvvCFDoYc2ciTkMrbDfRKybA4SoFbPmApump")
        assertNotNull(fromCa)
        assertEquals("Dfh5...pump", fromCa!!.displayLabel)

        val fromUrl = ShareExtractor.extractClipboardMint(
            "https://pump.fun/coin/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
        )
        assertNotNull(fromUrl)
        assertEquals("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263", fromUrl!!.mint)

        assertNull(ShareExtractor.extractClipboardMint("hello world meet me at 6pm"))
        assertNull(ShareExtractor.extractClipboardMint("BONK"))
    }

    @Test
    fun buildsOneTapExitGuardBundleAndEvaluatesTriggers() {
        val mint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
        val token = MarketToken(
            mint = mint,
            poolAddress = "pool",
            symbol = "BONK",
            name = "Bonk",
            imageUrl = null,
            dexName = "Raydium",
            priceUsd = 0.0000020,
            priceChange5m = 0.0,
            priceChange1h = 1.0,
            priceChange24h = 10.0,
            volume24hUsd = 2_000_000.0,
            liquidityUsd = 1_000_000.0,
            fdvUsd = 100_000_000.0,
            marketCapUsd = 100_000_000.0,
            buys24h = 500,
            sells24h = 300,
            buyRatio = 0.62,
            sparkline = emptyList(),
            coingeckoCoinId = "bonk",
            decimals = 5,
        )
        val guard = AlertEvaluator.buildExitGuardAlerts(token)
        assertEquals(3, guard.size)
        assertEquals(0.0000030, guard.first { it.type == AlertType.TAKE_PROFIT }.targetValue, 1e-9)
        assertEquals(0.0000016, guard.first { it.type == AlertType.STOP_LOSS }.targetValue, 1e-9)
        assertEquals(750_000.0, guard.first { it.type == AlertType.LIQUIDITY_DROP }.targetValue, 1.0)

        val snaps = mapOf(
            mint to AlertTokenSnapshot(
                mint = mint,
                symbol = "BONK",
                name = "Bonk",
                imageUrl = null,
                priceUsd = 0.0000032,
                priceChange24h = 60.0,
                liquidityUsd = 680_000.0,
            )
        )
        val events = AlertEvaluator.evaluate(guard, snaps)
        assertEquals(2, events.size)
        assertTrue(events.any { it.alert.type == AlertType.TAKE_PROFIT })
        assertTrue(events.any { it.alert.type == AlertType.LIQUIDITY_DROP })
    }

    @Test
    fun ignoresImmediateSingleTaskResultCanceledAndAllowsGenuineBackCancel() {
        // Immediate RESULT_CANCELED from warm singleTask wallet (START_DELIVERED_TO_TOP) must NOT kill session
        assertFalse(
            TrenchrMwaLink.shouldAbortOnActivityResult(
                elapsedMs = 12L,
                leftForWallet = false,
                hostResumed = true,
                sessionEstablished = false,
            )
        )
        assertFalse(
            TrenchrMwaLink.shouldAbortOnActivityResult(
                elapsedMs = 250L,
                leftForWallet = true,
                hostResumed = false,
                sessionEstablished = false,
            )
        )
        // Already established session must NOT abort
        assertFalse(
            TrenchrMwaLink.shouldAbortOnActivityResult(
                elapsedMs = 4_000L,
                leftForWallet = true,
                hostResumed = true,
                sessionEstablished = true,
            )
        )
        // Genuine manual return to Trenchr after >= 1.5s with no session established DOES abort cleanly
        assertTrue(
            TrenchrMwaLink.shouldAbortOnActivityResult(
                elapsedMs = 2_400L,
                leftForWallet = true,
                hostResumed = true,
                sessionEstablished = false,
            )
        )
    }
}
