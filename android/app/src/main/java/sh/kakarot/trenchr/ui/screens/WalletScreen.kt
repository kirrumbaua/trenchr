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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.ui.components.ChevronRightIcon
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.SettingsIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.components.TrenchrMark
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    walletAddress: String?,
    portfolio: WalletPortfolio?,
    skrDomain: String?,
    hasSgt: Boolean,
    cluster: String,
    isBusy: Boolean,
    isLoadingPortfolio: Boolean,
    statusNotice: String?,
    errorMessage: String?,
    onConnectWallet: () -> Unit,
    onVerifySeeker: () -> Unit,
    onRefreshPortfolio: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSelectCluster: (String) -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
    onSellHoldingClick: (WalletHolding) -> Unit,
) {
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        // Minimal Wallet top bar with Settings gear tucked cleanly on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Wallet",
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = (-0.5).sp,
                color = TrenchrColors.White,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (walletAddress != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshPortfolio),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoadingPortfolio) {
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { showSettings = true },
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsIcon(color = TrenchrColors.TextSecondary, size = 19.dp)
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)

        if (walletAddress == null) {
            // Ultra-clean disconnected wallet state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    TrenchrMark(size = 28.dp, color = TrenchrColors.White)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Connect your wallet",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Track live Solana balances, realized PnL, and swap directly from charts.",
                    fontFamily = GeistFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TrenchrColors.TextSecondary,
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage,
                        fontFamily = GeistFamily,
                        fontSize = 12.sp,
                        color = TrenchrColors.MarketRed,
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.White)
                        .clickable(enabled = !isBusy, onClick = onConnectWallet),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TrenchrColors.Black,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "Connect wallet",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = TrenchrColors.Black,
                        )
                    }
                }
            }
        } else {
            val displayIdentity = skrDomain ?: Formatters.shortAddress(walletAddress)
            val totalBalance = portfolio?.totalBalanceUsd ?: 0.0
            val holdings = portfolio?.holdings.orEmpty()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        // Profile identity + .skr / Seeker SGT pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = displayIdentity,
                                    fontFamily = GeistFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = TrenchrColors.White,
                                )
                                if (skrDomain != null) {
                                    Text(
                                        text = Formatters.shortAddress(walletAddress),
                                        fontFamily = GeistFamily,
                                        fontSize = 12.sp,
                                        color = TrenchrColors.TextMuted,
                                    )
                                }
                            }
                            if (hasSgt) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(TrenchrColors.Surface2)
                                        .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(99.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = "Seeker SGT",
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        color = TrenchrColors.White,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(TrenchrColors.Surface1)
                                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(99.dp))
                                        .clickable(enabled = !isBusy, onClick = onVerifySeeker)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = if (isBusy) "Verifying..." else "Verify Seeker",
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        color = TrenchrColors.TextSecondary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Total balance",
                            fontFamily = GeistFamily,
                            fontSize = 12.sp,
                            color = TrenchrColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatPortfolioUsd(totalBalance),
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 34.sp,
                            letterSpacing = (-1.0).sp,
                            color = TrenchrColors.White,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Realized / Unrealized PnL strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(TrenchrColors.Surface1)
                                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            PnlMetricCell(
                                label = "Realized PnL",
                                value = portfolio?.realizedPnlUsd,
                                modifier = Modifier.weight(1f),
                            )
                            PnlMetricCell(
                                label = "Unrealized PnL",
                                value = portfolio?.unrealizedPnlUsd,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (!statusNotice.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = statusNotice,
                                fontFamily = GeistFamily,
                                fontSize = 12.sp,
                                color = TrenchrColors.TextSecondary,
                            )
                        }
                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = errorMessage,
                                fontFamily = GeistFamily,
                                fontSize = 12.sp,
                                color = TrenchrColors.MarketRed,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                    Text(
                        text = "Holdings",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = TrenchrColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }

                if (holdings.isEmpty() && !isLoadingPortfolio) {
                    item {
                        Text(
                            text = "No Solana token balances found for this wallet.",
                            fontFamily = GeistFamily,
                            fontSize = 13.sp,
                            color = TrenchrColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = holdings,
                        key = { idx, h -> "${h.mint}_$idx" },
                        contentType = { _, _ -> "holding" },
                    ) { _, holding ->
                        HoldingRow(
                            holding = holding,
                            onClick = { onHoldingClick(holding) },
                            onSellClick = { onSellHoldingClick(holding) },
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = TrenchrColors.Hairline,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
            containerColor = TrenchrColors.Surface1,
            dragHandle = null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TrenchrColors.Surface1)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Settings",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = TrenchrColors.White,
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { showSettings = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Network",
                    fontFamily = GeistFamily,
                    fontSize = 13.sp,
                    color = TrenchrColors.TextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("mainnet" to "Mainnet", "devnet" to "Devnet").forEach { (id, label) ->
                        val selected = cluster == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) TrenchrColors.White else TrenchrColors.Black)
                                .border(
                                    0.5.dp,
                                    if (selected) TrenchrColors.White else TrenchrColors.Hairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectCluster(id) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontFamily = GeistFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                            )
                        }
                    }
                }

                if (walletAddress != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TrenchrColors.SecondaryButton)
                            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                            .clickable {
                                showSettings = false
                                onDisconnectWallet()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Disconnect wallet",
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = TrenchrColors.MarketRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PnlMetricCell(
    label: String,
    value: Double?,
    modifier: Modifier = Modifier,
) {
    val color = when {
        value == null -> TrenchrColors.TextSecondary
        value > 0.0 -> TrenchrColors.MarketGreen
        value < 0.0 -> TrenchrColors.MarketRed
        else -> TrenchrColors.White
    }
    Column(modifier = modifier) {
        Text(
            text = label,
            fontFamily = GeistFamily,
            fontSize = 11.sp,
            color = TrenchrColors.TextMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = Formatters.formatSignedCompactUsd(value),
            fontFamily = GeistFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = color,
        )
    }
}

@Composable
private fun HoldingRow(
    holding: WalletHolding,
    onClick: () -> Unit,
    onSellClick: () -> Unit,
) {
    val change = holding.priceChange24h
    val deltaColor = when {
        change == null -> TrenchrColors.TextMuted
        change >= 0.0 -> TrenchrColors.MarketGreen
        else -> TrenchrColors.MarketRed
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokenLogo(
            imageUrl = holding.imageUrl,
            symbol = holding.symbol,
            size = 36.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = holding.symbol,
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = TrenchrColors.White,
                maxLines = 1,
            )
            Text(
                text = "${Formatters.formatTokenAmount(holding.balance)} ${holding.symbol}",
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatPortfolioUsd(holding.valueUsd),
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = TrenchrColors.White,
            )
            Text(
                text = Formatters.formatSignedPercent(change),
                fontFamily = GeistFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = deltaColor,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(TrenchrColors.SecondaryButton)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(8.dp))
                .clickable(onClick = onSellClick)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = "Sell",
                fontFamily = GeistFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = TrenchrColors.White,
            )
        }
    }
}
