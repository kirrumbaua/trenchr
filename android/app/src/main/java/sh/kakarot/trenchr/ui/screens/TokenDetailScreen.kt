package sh.kakarot.trenchr.ui.screens

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.ui.components.BackArrowIcon
import sh.kakarot.trenchr.ui.components.BuySellBar
import sh.kakarot.trenchr.ui.components.InteractiveOhlcvChart
import sh.kakarot.trenchr.ui.components.PinStarIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun TokenDetailScreen(
    detail: TokenDetail?,
    selectedRange: ChartRange,
    isLoading: Boolean,
    isPinnedWidget: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onTogglePinWidget: () -> Unit,
    onOpenSwap: () -> Unit,
    onOpenAlert: () -> Unit,
) {
    var scrubIndex by remember(detail?.token?.mint, selectedRange) { mutableStateOf<Int?>(null) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackArrowIcon(color = TrenchrColors.White, size = 20.dp)
            }
            Spacer(modifier = Modifier.width(6.dp))

            if (detail != null) {
                TokenLogo(
                    imageUrl = detail.token.imageUrl,
                    symbol = detail.token.symbol,
                    size = 28.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.token.symbol,
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TrenchrColors.White,
                        maxLines = 1,
                    )
                    Text(
                        text = "${detail.token.name}  ${Formatters.shortAddress(detail.token.mint)}",
                        fontFamily = GeistFamily,
                        fontSize = 11.sp,
                        color = TrenchrColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePinWidget),
                    contentAlignment = Alignment.Center,
                ) {
                    PinStarIcon(
                        color = if (isPinnedWidget) TrenchrColors.White else TrenchrColors.TextMuted,
                        filled = isPinnedWidget,
                        size = 19.dp,
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (detail == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = errorMessage ?: "Unable to load token data",
                        fontFamily = GeistFamily,
                        fontSize = 14.sp,
                        color = TrenchrColors.TextSecondary,
                    )
                }
            }
            return
        }

        val token = detail.token
        val candles = detail.candles
        val scrubbedCandle = scrubIndex?.let { candles.getOrNull(it) }
        val activePrice = scrubbedCandle?.close ?: token.priceUsd

        val rangeDeltaPct = remember(candles, scrubbedCandle, token.priceChange24h) {
            if (candles.size >= 2) {
                val open = candles.first().close
                val current = scrubbedCandle?.close ?: candles.last().close
                if (open > 0.0) ((current - open) / open) * 100.0 else token.priceChange24h
            } else {
                token.priceChange24h
            }
        }
        val deltaPositive = (rangeDeltaPct ?: 0.0) >= 0.0
        val deltaColor = if (deltaPositive) TrenchrColors.MarketGreen else TrenchrColors.MarketRed

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            // Giant tabular live price & delta
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    text = Formatters.formatPriceUsd(activePrice),
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                    letterSpacing = (-1.0).sp,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = Formatters.formatSignedPercent(rangeDeltaPct),
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = deltaColor,
                    )
                    Text(
                        text = if (scrubbedCandle != null) {
                            formatCandleTimestamp(scrubbedCandle.ts, selectedRange)
                        } else {
                            "${selectedRange.label}  ${token.dexName}"
                        },
                        fontFamily = GeistFamily,
                        fontSize = 13.sp,
                        color = TrenchrColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Interactive OHLCV Canvas Chart with haptic finger-scrubbing
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (candles.size >= 2) {
                    InteractiveOhlcvChart(
                        candles = candles,
                        scrubIndex = scrubIndex,
                        onScrubChange = { scrubIndex = it },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TrenchrColors.White,
                                strokeWidth = 1.8.dp,
                            )
                        } else {
                            Text(
                                text = "Price history unavailable for this pool",
                                fontFamily = GeistFamily,
                                fontSize = 13.sp,
                                color = TrenchrColors.TextMuted,
                            )
                        }
                    }
                }
            }

            // Crisp monochrome range selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChartRange.entries.forEach { range ->
                    val selected = range == selectedRange
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) TrenchrColors.Surface2 else TrenchrColors.Black)
                            .border(
                                width = 0.5.dp,
                                color = if (selected) TrenchrColors.HairlineStrong else TrenchrColors.Hairline,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectRange(range) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = range.label,
                            fontFamily = GeistFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selected) TrenchrColors.White else TrenchrColors.TextMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Clean neutral #111113 market & holder depth card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrenchrColors.Surface1)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                    .padding(16.dp),
            ) {
                val thinLiquidity = token.liquidityUsd in 1.0..25_000.0
                StatRow(
                    label = "Pool liquidity",
                    value = Formatters.formatCompactUsd(token.liquidityUsd),
                    valueColor = if (thinLiquidity) TrenchrColors.MarketRed else TrenchrColors.White,
                )
                StatDivider()
                StatRow(
                    label = "24h volume",
                    value = Formatters.formatCompactUsd(token.volume24hUsd),
                )
                StatDivider()
                StatRow(
                    label = "FDV",
                    value = Formatters.formatCompactUsd(token.fdvUsd ?: token.marketCapUsd),
                )
                StatDivider()

                val buyPct = (token.buyRatio * 100).toInt().coerceIn(0, 100)
                val sellPct = 100 - buyPct
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "24h flow",
                            fontFamily = GeistFamily,
                            fontSize = 13.sp,
                            color = TrenchrColors.TextSecondary,
                        )
                        Text(
                            text = "${token.buys24h} buys ($buyPct%) / ${token.sells24h} sells ($sellPct%)",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = TrenchrColors.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BuySellBar(buyRatio = token.buyRatio)
                }

                if (detail.top10HolderPct != null) {
                    StatDivider()
                    val concentrated = detail.top10HolderPct >= 50.0
                    StatRow(
                        label = "Top 10 holders",
                        value = String.format(Locale.US, "%.1f%%", detail.top10HolderPct),
                        valueColor = if (concentrated) TrenchrColors.MarketRed else TrenchrColors.White,
                    )
                }

                if (detail.holderCount != null) {
                    StatDivider()
                    val deltaText = detail.holderDelta7dPct?.let {
                        " (${Formatters.formatSignedPercent(it)} 7d)"
                    }.orEmpty()
                    val holderColor = when {
                        detail.holderDelta7dPct == null -> TrenchrColors.White
                        detail.holderDelta7dPct >= 0.0 -> TrenchrColors.MarketGreen
                        else -> TrenchrColors.MarketRed
                    }
                    StatRow(
                        label = "Holders",
                        value = "${Formatters.formatCount(detail.holderCount)}$deltaText",
                        valueColor = holderColor,
                    )
                }
            }

            // Smart Money Top Traders (or Recent Whale Flow)
            if (detail.topTraders.isNotEmpty() || detail.recentWhaleTrades.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeading(
                    text = if (detail.topTraders.isNotEmpty()) "Top traders" else "Recent large trades",
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    if (detail.topTraders.isNotEmpty()) {
                        detail.topTraders.take(5).forEachIndexed { idx, trader ->
                            if (idx > 0) StatDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = Formatters.shortAddress(trader.address),
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = TrenchrColors.White,
                                    )
                                    Text(
                                        text = "Bought ${Formatters.formatCompactUsd(trader.totalBuyUsd)} / Sold ${Formatters.formatCompactUsd(trader.totalSellUsd)}",
                                        fontFamily = GeistFamily,
                                        fontSize = 11.sp,
                                        color = TrenchrColors.TextMuted,
                                    )
                                }
                                Text(
                                    text = Formatters.formatSignedCompactUsd(trader.realizedPnlUsd),
                                    fontFamily = GeistFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = if (trader.realizedPnlUsd >= 0.0) {
                                        TrenchrColors.MarketGreen
                                    } else {
                                        TrenchrColors.MarketRed
                                    },
                                )
                            }
                        }
                    } else {
                        detail.recentWhaleTrades.take(5).forEachIndexed { idx, tr ->
                            if (idx > 0) StatDivider()
                            val isBuy = tr.kind.equals("buy", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isBuy) "Buy" else "Sell",
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (isBuy) TrenchrColors.MarketGreen else TrenchrColors.MarketRed,
                                        modifier = Modifier.width(34.dp),
                                    )
                                    Text(
                                        text = Formatters.shortAddress(tr.traderAddress),
                                        fontFamily = GeistFamily,
                                        fontSize = 13.sp,
                                        color = TrenchrColors.TextSecondary,
                                    )
                                }
                                Text(
                                    text = Formatters.formatCompactUsd(tr.volumeUsd),
                                    fontFamily = GeistFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = TrenchrColors.White,
                                )
                            }
                        }
                    }
                }
            }

            // Live CoinGecko Insights
            if (detail.insights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                SectionHeading(text = "Market brief")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    detail.insights.take(2).forEachIndexed { idx, insight ->
                        if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                        Column {
                            Text(
                                text = insight.title,
                                fontFamily = GeistFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = TrenchrColors.White,
                            )
                            if (insight.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = insight.description,
                                    fontFamily = GeistFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = TrenchrColors.TextSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Data via CoinGecko API",
                fontFamily = GeistFamily,
                fontSize = 11.sp,
                color = TrenchrColors.TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            )
        }

        // Sticky OKX / Apple pure black bottom action bar
        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TrenchrColors.Black)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.SecondaryButton)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenAlert),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Alert",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.White,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.7f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.White)
                    .clickable(onClick = onOpenSwap),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Swap",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.Black,
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = TrenchrColors.TextSecondary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TrenchrColors.White,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontFamily = GeistFamily,
            fontSize = 13.sp,
            color = TrenchrColors.TextSecondary,
        )
        Text(
            text = value,
            fontFamily = GeistFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = valueColor,
        )
    }
}

@Composable
private fun StatDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
}

private fun formatCandleTimestamp(tsSeconds: Long, range: ChartRange): String {
    val date = Date(tsSeconds * 1000L)
    val pattern = when (range) {
        ChartRange.H1, ChartRange.H24 -> "MMM d, HH:mm"
        ChartRange.D7, ChartRange.D30 -> "MMM d, yyyy"
    }
    return SimpleDateFormat(pattern, Locale.US).format(date)
}
