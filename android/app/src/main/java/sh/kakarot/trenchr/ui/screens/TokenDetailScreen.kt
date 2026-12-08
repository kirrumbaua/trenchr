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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sh.kakarot.trenchr.domain.ChartRange
import sh.kakarot.trenchr.domain.ExitVerdict
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.SwapGuardEvaluator
import sh.kakarot.trenchr.domain.TokenDetail
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.ui.components.BackArrowIcon
import sh.kakarot.trenchr.ui.components.BuySellBar
import sh.kakarot.trenchr.ui.components.ChartShimmerBox
import sh.kakarot.trenchr.ui.components.ChevronRightIcon
import sh.kakarot.trenchr.ui.components.InteractiveOhlcvChart
import sh.kakarot.trenchr.ui.components.PinStarIcon
import sh.kakarot.trenchr.ui.components.SkeletonBar
import sh.kakarot.trenchr.ui.components.SkeletonCircle
import sh.kakarot.trenchr.ui.components.SkeletonFillBar
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.components.rememberShimmerBrush
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun TokenDetailScreen(
    detail: TokenDetail?,
    heldHolding: WalletHolding?,
    selectedRange: ChartRange,
    isLoading: Boolean,
    isPinnedWidget: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectRange: (ChartRange) -> Unit,
    onTogglePinWidget: () -> Unit,
    onOpenSwapBuy: () -> Unit,
    onOpenSwapSell: () -> Unit,
    onOpenAlert: () -> Unit,
    onInspectTraderWallet: (String) -> Unit,
) {
    var scrubIndex by remember(detail?.token?.mint, selectedRange) { mutableStateOf<Int?>(null) }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        // Minimal pure monochrome top bar with >=48dp Back & Pin targets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .semantics {
                        contentDescription = "Navigate back"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                BackArrowIcon(color = TrenchrColors.White, size = 20.dp)
            }

            if (detail != null) {
                TokenLogo(
                    imageUrl = detail.token.imageUrl,
                    symbol = detail.token.symbol,
                    size = 30.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.token.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = TrenchrColors.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${detail.token.name} · ${Formatters.shortAddress(detail.token.mint)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePinWidget)
                        .semantics {
                            contentDescription = if (isPinnedWidget) {
                                "Pinned to home screen widget"
                            } else {
                                "Pin token to home screen widget"
                            }
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PinStarIcon(
                        color = if (isPinnedWidget) TrenchrColors.White else TrenchrColors.TextMuted,
                        filled = isPinnedWidget,
                        size = 20.dp,
                    )
                }
            } else if (isLoading) {
                val topBrush = rememberShimmerBrush()
                SkeletonCircle(size = 30.dp, brush = topBrush)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonBar(width = 76.dp, height = 14.dp, brush = topBrush)
                    Spacer(modifier = Modifier.height(5.dp))
                    SkeletonBar(width = 128.dp, height = 10.dp, brush = topBrush)
                }
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SkeletonCircle(size = 20.dp, brush = topBrush)
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (detail == null) {
            if (isLoading) {
                TokenDetailLoadingSkeletonBody(
                    hasHeldPosition = heldHolding != null && heldHolding.balance > 0.0,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = errorMessage ?: "Unable to load token data",
                        style = MaterialTheme.typography.bodyMedium,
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
        val thinVolume = remember(token) { SwapGuardEvaluator.isThinVolume(token) }
        val thinLiquidity = token.liquidityUsd in 1.0..25_000.0

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            // Large tabular live price & delta
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    text = Formatters.formatPriceUsd(activePrice),
                    style = MaterialTheme.typography.displaySmall,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = Formatters.formatSignedPercent(rangeDeltaPct),
                        style = MaterialTheme.typography.titleSmall,
                        color = deltaColor,
                    )
                    Text(
                        text = if (scrubbedCandle != null) {
                            formatCandleTimestamp(scrubbedCandle.ts, selectedRange)
                        } else {
                            "${selectedRange.label} · ${token.dexName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TrenchrColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Pure OHLCV Canvas Chart (no Y-axis stretching, no colored overlays)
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
                } else if (isLoading) {
                    ChartShimmerBox()
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Price history unavailable for this pool",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrenchrColors.TextMuted,
                        )
                    }
                }
            }

            // Range selector with >=48dp touch targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChartRange.entries.forEach { range ->
                    val selected = range == selectedRange
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onSelectRange(range) }
                            .semantics {
                                contentDescription = "Show ${range.label} chart"
                                role = Role.Tab
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) TrenchrColors.Surface2 else TrenchrColors.Black)
                                .border(
                                    width = 0.5.dp,
                                    color = if (selected) TrenchrColors.HairlineStrong else TrenchrColors.Hairline,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) TrenchrColors.White else TrenchrColors.TextMuted,
                            )
                        }
                    }
                }
            }

            // Connected or watched wallet holding row
            if (heldHolding != null && heldHolding.balance > 0.0) {
                Spacer(modifier = Modifier.height(8.dp))
                HeldPositionCard(
                    heldHolding = heldHolding,
                    canSell = true,
                    onOpenSwapSell = onOpenSwapSell,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ONE flat OKX / Apple-style hairline list (zero nested cards, plain everyday language)
            val radar = detail.exitRadar
            val safety = detail.safety
            val buyPct = (token.buyRatio * 100).toInt().coerceIn(0, 100)
            val sellPct = 100 - buyPct

            val authSafe = safety.mintAuthorityActive == false && safety.freezeAuthorityActive == false
            val authDanger = safety.mintAuthorityActive == true || safety.freezeAuthorityActive == true
            val contractValue = when {
                safety.mintAuthorityActive == true -> "Mint active"
                safety.freezeAuthorityActive == true -> "Freeze active"
                authSafe -> "Mint & freeze off"
                else -> "Unverified"
            }
            val contractColor = when {
                authDanger -> TrenchrColors.MarketRed
                authSafe && !thinVolume && !thinLiquidity -> TrenchrColors.MarketGreen
                else -> TrenchrColors.White
            }

            val tradersValue = if (radar.tradersAnalyzed > 0) {
                "${radar.winnersHoldingCount} of ${radar.tradersAnalyzed} holding"
            } else {
                "No trader history"
            }
            val tradersColor = when {
                radar.tradersAnalyzed < 3 -> TrenchrColors.TextSecondary
                radar.verdict == ExitVerdict.CROWDED || radar.verdict == ExitVerdict.DANGER -> TrenchrColors.MarketRed
                radar.verdict == ExitVerdict.EARLY && !thinVolume -> TrenchrColors.MarketGreen
                else -> TrenchrColors.White
            }

            val lockValue = when {
                safety.lockedLiquidityPct != null -> "${safety.lockedLiquidityPct.toInt()}%"
                safety.launchpadGraduationPct != null && safety.launchpadCompleted == false ->
                    "${safety.launchpadGraduationPct.toInt()}% curve"
                else -> "Unlocked"
            }
            val lockColor = when {
                safety.lockedLiquidityPct != null && safety.lockedLiquidityPct < 50.0 -> TrenchrColors.MarketRed
                (safety.lockedLiquidityPct ?: 0.0) >= 80.0 && !thinVolume && !thinLiquidity -> TrenchrColors.MarketGreen
                else -> TrenchrColors.White
            }

            val top10Value = buildString {
                append(detail.top10HolderPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "--")
                if (safety.devHoldingPct != null && safety.devHoldingPct >= 1.0) {
                    append(String.format(Locale.US, " · Creator %.1f%%", safety.devHoldingPct))
                }
            }
            val top10Color = when {
                detail.top10HolderPct == null -> TrenchrColors.TextSecondary
                detail.top10HolderPct >= 50.0 || (safety.devHoldingPct ?: 0.0) >= 10.0 -> TrenchrColors.MarketRed
                detail.top10HolderPct < 35.0 && !thinVolume -> TrenchrColors.MarketGreen
                else -> TrenchrColors.White
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrenchrColors.Surface1)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                StatRow(
                    label = "Top traders",
                    value = tradersValue,
                    valueColor = tradersColor,
                )
                StatDivider()
                StatRow(
                    label = "Contract",
                    value = contractValue,
                    valueColor = contractColor,
                )
                StatDivider()
                StatRow(
                    label = "Liquidity lock",
                    value = lockValue,
                    valueColor = lockColor,
                )
                StatDivider()
                StatRow(
                    label = "Top 10 wallets",
                    value = top10Value,
                    valueColor = top10Color,
                )
                StatDivider()
                StatRow(
                    label = "Pool liquidity",
                    value = if (thinLiquidity) {
                        "${Formatters.formatCompactUsd(token.liquidityUsd)} · Thin"
                    } else {
                        Formatters.formatCompactUsd(token.liquidityUsd)
                    },
                    valueColor = if (thinLiquidity) TrenchrColors.MarketRed else TrenchrColors.White,
                )
                StatDivider()
                StatRow(
                    label = "24h volume",
                    value = if (thinVolume) {
                        "${Formatters.formatCompactUsd(token.volume24hUsd)} · Thin volume"
                    } else {
                        Formatters.formatCompactUsd(token.volume24hUsd)
                    },
                    valueColor = if (thinVolume) TrenchrColors.MarketRed else TrenchrColors.White,
                )
                StatDivider()
                StatRow(
                    label = "FDV",
                    value = Formatters.formatCompactUsd(token.fdvUsd ?: token.marketCapUsd),
                )
                if (safety.poolAgeHours != null) {
                    StatDivider()
                    StatRow(
                        label = "Pool age",
                        value = Formatters.formatPoolAge(safety.poolAgeHours),
                    )
                }
                StatDivider()

                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "24h flow",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrenchrColors.TextSecondary,
                        )
                        Text(
                            text = "${token.buys24h} buys ($buyPct%) / ${token.sells24h} sells ($sellPct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TrenchrColors.White,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BuySellBar(buyRatio = token.buyRatio)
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

            // Clickable Top Traders / Recent Large Trades (flat hairline list)
            if (detail.topTraders.isNotEmpty() || detail.recentWhaleTrades.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (detail.topTraders.isNotEmpty()) "Top traders" else "Recent large trades",
                        style = MaterialTheme.typography.titleSmall,
                        color = TrenchrColors.TextSecondary,
                    )
                    Text(
                        text = "Tap wallet to inspect",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp)),
                ) {
                    if (detail.topTraders.isNotEmpty()) {
                        detail.topTraders.take(5).forEachIndexed { idx, trader ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = TrenchrColors.Hairline,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable { onInspectTraderWallet(trader.address) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = Formatters.shortAddress(trader.address),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TrenchrColors.White,
                                        )
                                        Text(
                                            text = if (trader.stillHolding) "Holding" else "Exited",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (trader.stillHolding) {
                                                TrenchrColors.MarketGreen
                                            } else {
                                                TrenchrColors.TextMuted
                                            },
                                        )
                                    }
                                    val entryStr = trader.averageBuyPriceUsd?.takeIf { it > 0.0 }?.let {
                                        "Avg ${Formatters.formatPriceUsd(it)} · "
                                    }.orEmpty()
                                    Text(
                                        text = "${entryStr}Bought ${Formatters.formatCompactUsd(trader.totalBuyUsd)} / Sold ${Formatters.formatCompactUsd(trader.totalSellUsd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TrenchrColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = Formatters.formatSignedCompactUsd(trader.realizedPnlUsd),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (trader.realizedPnlUsd >= 0.0) {
                                        TrenchrColors.MarketGreen
                                    } else {
                                        TrenchrColors.MarketRed
                                    },
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                ChevronRightIcon(color = TrenchrColors.TextMuted, size = 14.dp)
                            }
                        }
                    } else {
                        detail.recentWhaleTrades.take(5).forEachIndexed { idx, tr ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = TrenchrColors.Hairline,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            val isBuy = tr.kind.equals("buy", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clickable { onInspectTraderWallet(tr.traderAddress) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isBuy) "Buy" else "Sell",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isBuy) TrenchrColors.MarketGreen else TrenchrColors.MarketRed,
                                        modifier = Modifier.width(38.dp),
                                    )
                                    Text(
                                        text = Formatters.shortAddress(tr.traderAddress),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TrenchrColors.TextSecondary,
                                    )
                                }
                                Text(
                                    text = Formatters.formatCompactUsd(tr.volumeUsd),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TrenchrColors.White,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                ChevronRightIcon(color = TrenchrColors.TextMuted, size = 14.dp)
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
                                style = MaterialTheme.typography.titleSmall,
                                color = TrenchrColors.White,
                            )
                            if (insight.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = insight.description,
                                    style = MaterialTheme.typography.bodySmall,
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
                text = "Powered by CoinGecko API",
                style = MaterialTheme.typography.labelSmall,
                color = TrenchrColors.TextMuted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            )
        }

        // Sticky pure-black bottom action bar: clean Alert + Swap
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
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.SecondaryButton)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenAlert)
                    .semantics {
                        contentDescription = "Set alert for ${token.symbol}"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Alert",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrenchrColors.White,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1.55f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.White)
                    .clickable(onClick = onOpenSwapBuy)
                    .semantics {
                        contentDescription = "Swap ${token.symbol}"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Swap",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrenchrColors.Black,
                )
            }
        }
    }
}

@Composable
private fun HeldPositionCard(
    heldHolding: WalletHolding,
    canSell: Boolean,
    onOpenSwapSell: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val avgStr = heldHolding.averageBuyPriceUsd?.takeIf { it > 0.0 }?.let {
                " · Avg ${Formatters.formatPriceUsd(it)}"
            }.orEmpty()
            Text(
                text = "Position$avgStr",
                style = MaterialTheme.typography.labelSmall,
                color = TrenchrColors.TextMuted,
            )
            Text(
                text = "${Formatters.formatTokenAmount(heldHolding.balance)} ${heldHolding.symbol} (${Formatters.formatPortfolioUsd(heldHolding.valueUsd)})",
                style = MaterialTheme.typography.titleSmall,
                color = TrenchrColors.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (canSell) TrenchrColors.SecondaryButton else TrenchrColors.Surface2)
                .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(8.dp))
                .then(
                    if (canSell) {
                        Modifier
                            .clickable(onClick = onOpenSwapSell)
                            .semantics {
                                contentDescription = "Sell ${heldHolding.symbol}"
                                role = Role.Button
                            }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Sell",
                style = MaterialTheme.typography.labelLarge,
                color = if (canSell) TrenchrColors.White else TrenchrColors.TextMuted,
            )
        }
    }
}

@Composable
private fun TokenDetailLoadingSkeletonBody(
    hasHeldPosition: Boolean,
    modifier: Modifier = Modifier,
) {
    val brush = rememberShimmerBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // Uniform price & delta header skeleton
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                SkeletonBar(width = 146.dp, height = 32.dp, brush = brush, radius = 6.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBar(width = 54.dp, height = 14.dp, brush = brush)
                    SkeletonBar(width = 94.dp, height = 12.dp, brush = brush)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Plain rectangle 200dp chart placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                ChartShimmerBox()
            }

            // 4 uniform timeframe shimmer blocks (no real labels)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(brush),
                        )
                    }
                }
            }

            if (hasHeldPosition) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SkeletonBar(width = 64.dp, height = 10.dp, brush = brush)
                        Spacer(modifier = Modifier.height(6.dp))
                        SkeletonBar(width = 156.dp, height = 14.dp, brush = brush)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SkeletonBar(width = 64.dp, height = 40.dp, brush = brush, radius = 8.dp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Uniform hairline metrics skeleton (both left labels & right values are shimmers)
            val statWidths = listOf(
                78.dp to 88.dp,
                62.dp to 96.dp,
                86.dp to 44.dp,
                90.dp to 52.dp,
                84.dp to 60.dp,
                72.dp to 62.dp,
                40.dp to 56.dp,
                60.dp to 38.dp,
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
                statWidths.forEach { (leftW, rightW) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBar(width = leftW, height = 12.dp, brush = brush)
                        SkeletonBar(width = rightW, height = 12.dp, brush = brush)
                    }
                    StatDivider()
                }
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SkeletonBar(width = 58.dp, height = 12.dp, brush = brush)
                        SkeletonBar(width = 132.dp, height = 11.dp, brush = brush)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SkeletonFillBar(height = 4.dp, brush = brush, radius = 99.dp)
                }
                StatDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SkeletonBar(width = 54.dp, height = 12.dp, brush = brush)
                    SkeletonBar(width = 84.dp, height = 12.dp, brush = brush)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }

        // Uniform bottom action bar shimmer buttons (zero text)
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
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush),
            )
            Box(
                modifier = Modifier
                    .weight(1.55f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = TrenchrColors.TextSecondary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    valueColor: Color = TrenchrColors.White,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TrenchrColors.TextSecondary,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
