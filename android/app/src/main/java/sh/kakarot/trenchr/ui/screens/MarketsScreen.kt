package sh.kakarot.trenchr.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.domain.ClipboardCandidate
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.MarketTab
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.ui.components.BuySellBar
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.MarketListSkeleton
import sh.kakarot.trenchr.ui.components.MiniSparkline
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.ScanFrameIcon
import sh.kakarot.trenchr.ui.components.SearchGlyphIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.components.TrenchrMark
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun MarketsScreen(
    activeTab: MarketTab,
    tokens: List<MarketToken>,
    searchQuery: String,
    searchResults: List<MarketToken>,
    clipboardCandidate: ClipboardCandidate?,
    isLoading: Boolean,
    isSearching: Boolean,
    errorMessage: String?,
    onSelectTab: (MarketTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onScanImageClick: () -> Unit,
    onOpenClipboardCandidate: () -> Unit,
    onDismissClipboardCandidate: () -> Unit,
    onRefresh: () -> Unit,
    onTokenClick: (MarketToken) -> Unit,
) {
    val displayed = if (searchQuery.isNotBlank()) searchResults else tokens

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        // Minimal OKX / X monochrome header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrenchrMark(size = 20.dp, color = TrenchrColors.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Trenchr",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.5).sp,
                    color = TrenchrColors.White,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading && displayed.isNotEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 1.6.dp,
                    )
                } else {
                    RefreshGlyphIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
                }
            }
        }

        // Crisp monochrome search bar with quiet image-scan icon tucked at right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(TrenchrColors.Surface1)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchGlyphIcon(color = TrenchrColors.TextMuted, size = 16.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search ticker or paste CA",
                        fontFamily = GeistFamily,
                        fontSize = 14.sp,
                        color = TrenchrColors.TextMuted,
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = GeistFamily,
                        fontSize = 14.sp,
                        color = TrenchrColors.White,
                    ),
                    cursorBrush = SolidColor(TrenchrColors.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClearSearch),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 15.dp)
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onScanImageClick),
                    contentAlignment = Alignment.Center,
                ) {
                    ScanFrameIcon(color = TrenchrColors.TextSecondary, size = 17.dp)
                }
            }
        }

        // Clipboard Solana CA auto-detect pill (instant 1-tap from X / Telegram)
        if (clipboardCandidate != null && searchQuery.isBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.Surface1)
                    .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenClipboardCandidate)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Copied Solana CA",
                        fontFamily = GeistFamily,
                        fontSize = 11.sp,
                        color = TrenchrColors.TextMuted,
                    )
                    Text(
                        text = clipboardCandidate.displayLabel,
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = TrenchrColors.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TrenchrColors.White)
                        .clickable(onClick = onOpenClipboardCandidate)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Open",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = TrenchrColors.Black,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismissClipboardCandidate),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyphIcon(color = TrenchrColors.TextMuted, size = 13.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter row (Trending / Volume / Gainers)
        if (searchQuery.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MarketTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) TrenchrColors.White else TrenchrColors.Surface1)
                            .border(
                                width = 0.5.dp,
                                color = if (selected) TrenchrColors.White else TrenchrColors.Hairline,
                                shape = RoundedCornerShape(99.dp),
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = GeistFamily,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        // Column header aligned to sparkline + price columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Token / Liquidity",
                fontFamily = GeistFamily,
                fontSize = 11.sp,
                color = TrenchrColors.TextMuted,
                modifier = Modifier.weight(1f),
            )
            Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "24h",
                    fontFamily = GeistFamily,
                    fontSize = 11.sp,
                    color = TrenchrColors.TextMuted,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.width(88.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    text = "Price / Move",
                    fontFamily = GeistFamily,
                    fontSize = 11.sp,
                    color = TrenchrColors.TextMuted,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)

        when {
            (isLoading || isSearching) && displayed.isEmpty() -> {
                MarketListSkeleton(rowCount = 8)
            }
            errorMessage != null && displayed.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = errorMessage,
                        fontFamily = GeistFamily,
                        fontSize = 14.sp,
                        color = TrenchrColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(TrenchrColors.White)
                            .clickable(onClick = onRefresh)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Retry",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TrenchrColors.Black,
                        )
                    }
                }
            }
            displayed.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No matching Solana pools",
                        fontFamily = GeistFamily,
                        fontSize = 14.sp,
                        color = TrenchrColors.TextMuted,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 18.dp),
                ) {
                    itemsIndexed(
                        items = displayed,
                        key = { idx, t -> "${t.mint}_${t.poolAddress}_$idx" },
                        contentType = { _, _ -> "token_row" },
                    ) { _, token ->
                        MarketTokenRow(
                            token = token,
                            onClick = { onTokenClick(token) },
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = TrenchrColors.Hairline,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    item(contentType = "footer") {
                        Text(
                            text = "Data via CoinGecko API",
                            fontFamily = GeistFamily,
                            fontSize = 11.sp,
                            color = TrenchrColors.TextMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketTokenRow(
    token: MarketToken,
    onClick: () -> Unit,
) {
    val change24h = token.priceChange24h
    val change1h = token.priceChange1h
    val isPositive = (change24h ?: change1h ?: 0.0) >= 0.0
    val deltaColor = if (isPositive) TrenchrColors.MarketGreen else TrenchrColors.MarketRed
    val buyPct = (token.buyRatio * 100).toInt().coerceIn(0, 100)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokenLogo(
            imageUrl = token.imageUrl,
            symbol = token.symbol,
            size = 36.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = token.symbol,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (change1h != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "1h ${Formatters.formatSignedPercent(change1h)}",
                        fontFamily = GeistFamily,
                        fontSize = 11.sp,
                        color = if (change1h >= 0.0) TrenchrColors.MarketGreen else TrenchrColors.MarketRed,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "TVL ${Formatters.formatCompactUsd(token.liquidityUsd)}  Buy $buyPct%",
                fontFamily = GeistFamily,
                fontSize = 11.sp,
                color = TrenchrColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(5.dp))
            BuySellBar(
                buyRatio = token.buyRatio,
                modifier = Modifier.width(82.dp),
            )
        }

        MiniSparkline(
            points = token.sparkline,
            isPositive = isPositive,
            modifier = Modifier
                .width(56.dp)
                .height(26.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.width(88.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = Formatters.formatPriceUsd(token.priceUsd),
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = TrenchrColors.White,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = Formatters.formatSignedPercent(change24h),
                fontFamily = GeistFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = deltaColor,
                maxLines = 1,
            )
        }
    }
}
