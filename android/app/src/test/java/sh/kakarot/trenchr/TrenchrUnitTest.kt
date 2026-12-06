package sh.kakarot.trenchr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertTokenSnapshot
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.domain.ShareExtractor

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
    fun evaluatesTakeProfitStopLossAndLiquidityDropTriggers() {
        val mint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
        val alerts = listOf(
            PriceAlert("1", mint, "BONK", "Bonk", null, AlertType.TAKE_PROFIT, 0.0000020, 0.0000018),
            PriceAlert("2", mint, "BONK", "Bonk", null, AlertType.STOP_LOSS, 0.0000015, 0.0000018),
            PriceAlert("3", mint, "BONK", "Bonk", null, AlertType.LIQUIDITY_DROP, 500_000.0, 900_000.0),
        )
        val snaps = mapOf(
            mint to AlertTokenSnapshot(
                mint = mint,
                symbol = "BONK",
                name = "Bonk",
                imageUrl = null,
                priceUsd = 0.0000022,
                priceChange24h = 22.0,
                liquidityUsd = 420_000.0,
            )
        )
        val events = AlertEvaluator.evaluate(alerts, snaps)
        assertEquals(2, events.size)
        assertTrue(events.any { it.alert.id == "1" && it.title.contains("take profit") })
        assertTrue(events.any { it.alert.id == "3" && it.title.contains("liquidity") })
    }
}
