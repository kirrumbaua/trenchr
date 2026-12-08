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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onOpenCameraScanner: () -> Unit,
    onOpenClipboardCandidate: () -> Unit,
    onDismissClipboardCandidate: () -> Unit,
    onRefresh: () -> Unit,
    onTokenClick: (MarketToken) -> Unit,
) {
    val displayed = if (searchQuery.isNotBlank()) searchResults else tokens

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal monochrome header with >=48dp refresh target
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TrenchrMark(size = 20.dp, color = TrenchrColors.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trenchr",
                        style = MaterialTheme.typography.titleLarge,
                        color = TrenchrColors.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRefresh)
                        .semantics {
                            contentDescription = "Refresh Solana markets"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading && displayed.isNotEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TrenchrColors.White,
                            strokeWidth = 1.75.dp,
                        )
                    } else {
                        RefreshGlyphIcon(color = TrenchrColors.TextSecondary, size = 19.dp)
                    }
                }
            }

            // >=48dp monochrome search bar with >=48dp Clear / Camera Lens trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TrenchrColors.Surface1)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                    .padding(start = 14.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchGlyphIcon(color = TrenchrColors.TextMuted, size = 16.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search ticker or paste Solana CA",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TrenchrColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TrenchrColors.White),
                        cursorBrush = SolidColor(TrenchrColors.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onClearSearch)
                            .semantics {
                                contentDescription = "Clear search"
                                role = Role.Button
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenCameraScanner)
                            .semantics {
                                contentDescription = "Open live QR and chart scanner"
                                role = Role.Button
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ScanFrameIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
                    }
                }
            }

            // Clipboard Solana CA auto-detect banner (>=48dp touch targets)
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
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Copied Solana CA",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrenchrColors.TextMuted,
                        )
                        Text(
                            text = clipboardCandidate.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = TrenchrColors.White,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 56.dp, minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TrenchrColors.White)
                            .clickable(onClick = onOpenClipboardCandidate)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TrenchrColors.Black,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismissClipboardCandidate)
                            .semantics {
                                contentDescription = "Dismiss copied contract address"
                                role = Role.Button
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextMuted, size = 14.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter row (Trending / Volume / Gainers) with >=48dp minimum touch target height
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
                                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                                .clickable { onSelectTab(tab) }
                                .semantics {
                                    contentDescription = "Filter by ${tab.label}"
                                    role = Role.Tab
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (selected) TrenchrColors.White else TrenchrColors.Surface1)
                                    .border(
                                        width = 0.5.dp,
                                        color = if (selected) TrenchrColors.White else TrenchrColors.Hairline,
                                        shape = RoundedCornerShape(99.dp),
                                    )
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                                )
                            }
                        }
                    }
                }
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
                    style = MaterialTheme.typography.labelSmall,
                    color = TrenchrColors.TextMuted,
                    modifier = Modifier.weight(1f),
                )
                Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "24h",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.width(92.dp), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = "Price / Move",
                        style = MaterialTheme.typography.labelSmall,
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = TrenchrColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 120.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrenchrColors.White)
                                .clickable(onClick = onRefresh)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelLarge,
                                color = TrenchrColors.Black,
                            )
                        }
                    }
                }
                displayed.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "No matching Solana pools",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TrenchrColors.TextMuted,
                        )
                        if (searchQuery.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 140.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TrenchrColors.Surface1)
                                    .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(12.dp))
                                    .clickable(onClick = onClearSearch)
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Clear search",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TrenchrColors.White,
                                )
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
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
                                text = "Powered by CoinGecko API",
                                style = MaterialTheme.typography.labelSmall,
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

        // Single thumb-zone primary FAB for the phone-only live QR & chart scanner
        ExtendedFloatingActionButton(
            onClick = onOpenCameraScanner,
            containerColor = TrenchrColors.White,
            contentColor = TrenchrColors.Black,
            shape = RoundedCornerShape(16.dp),
            icon = { ScanFrameIcon(color = TrenchrColors.Black, size = 18.dp) },
            text = {
                Text(
                    text = "Scan",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrenchrColors.Black,
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .semantics { contentDescription = "Scan token QR code or chart with camera" },
        )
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
            .defaultMinSize(minHeight = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokenLogo(
            imageUrl = token.imageUrl,
            symbol = token.symbol,
            size = 38.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = token.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = TrenchrColors.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (change1h != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "1h ${Formatters.formatSignedPercent(change1h)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (change1h >= 0.0) TrenchrColors.MarketGreen else TrenchrColors.MarketRed,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "TVL ${Formatters.formatCompactUsd(token.liquidityUsd)} · Buy $buyPct%",
                style = MaterialTheme.typography.labelSmall,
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
            modifier = Modifier.defaultMinSize(minWidth = 96.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = Formatters.formatPriceUsd(token.priceUsd),
                style = MaterialTheme.typography.titleMedium,
                color = TrenchrColors.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = Formatters.formatSignedPercent(change24h),
                style = MaterialTheme.typography.labelMedium,
                color = deltaColor,
                maxLines = 1,
            )
        }
    }
}
