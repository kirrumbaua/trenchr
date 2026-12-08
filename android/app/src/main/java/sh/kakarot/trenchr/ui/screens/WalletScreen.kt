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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solanamobile.seekerconnect.WalletAvailability
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.SearchGlyphIcon
import sh.kakarot.trenchr.ui.components.SettingsIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.components.TrenchrMark
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

private val LIVE_WATCH_PRESETS = listOf(
    "Active Solana Trader" to "8dEk1NCgwiubVkGFR2sFFZjfnjHtunneJFydwZUFSSAN",
    "Top PnL Whale" to "AgmLJBMDCqWynYnQiPCuj9ewsNNsBJXyzoUhD9LJzN51",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    walletAddress: String?,
    walletAvailability: WalletAvailability = WalletAvailability.NONE,
    portfolio: WalletPortfolio?,
    skrDomain: String?,
    hasSgt: Boolean,
    cluster: String,
    isBusy: Boolean,
    isLoadingPortfolio: Boolean,
    statusNotice: String?,
    errorMessage: String?,
    watchWalletQuery: String = "",
    watchedPortfolio: WalletPortfolio? = null,
    isLoadingWatchWallet: Boolean = false,
    watchWalletError: String? = null,
    onConnectWallet: () -> Unit,
    onVerifySeeker: () -> Unit,
    onRefreshPortfolio: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSelectCluster: (String) -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
    onSellHoldingClick: (WalletHolding) -> Unit,
    onWatchWalletQueryChange: (String) -> Unit = {},
    onSubmitWatchWallet: () -> Unit = {},
    onWatchPresetWallet: (String) -> Unit = {},
    onClearWatchedWallet: () -> Unit = {},
) {
    var showSettings by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Wallet",
                style = MaterialTheme.typography.headlineSmall,
                color = TrenchrColors.White,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (walletAddress != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Refresh wallet portfolio" }
                            .clickable(role = Role.Button, onClick = onRefreshPortfolio),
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
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Open wallet settings" }
                        .clickable(role = Role.Button) { showSettings = true },
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsIcon(color = TrenchrColors.TextSecondary, size = 20.dp)
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)

        if (walletAddress == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(TrenchrColors.Surface1)
                            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TrenchrColors.Black)
                                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            TrenchrMark(size = 24.dp, color = TrenchrColors.White)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Connect Solana wallet",
                            style = MaterialTheme.typography.titleLarge,
                            color = TrenchrColors.White,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign swaps via Seed Vault, resolve your .skr domain, and verify Seeker SGT for unlimited alert slots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrenchrColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        WalletAvailabilityPill(availability = walletAvailability)

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = TrenchrColors.MarketRed,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        SeekerConnectButton(
                            onClick = onConnectWallet,
                            enabled = !isBusy,
                            darkTheme = true,
                        )
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(TrenchrColors.Surface1)
                            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(16.dp))
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "Watch any .skr domain or wallet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TrenchrColors.White,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Preview live balances, realized PnL, and average entry prices without connecting a wallet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrenchrColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TrenchrColors.Black)
                                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SearchGlyphIcon(color = TrenchrColors.TextMuted, size = 16.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (watchWalletQuery.isEmpty()) {
                                        Text(
                                            text = "name.skr or Solana address",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TrenchrColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = watchWalletQuery,
                                        onValueChange = onWatchWalletQueryChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = GeistFamily,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum",
                                            color = TrenchrColors.White,
                                        ),
                                        cursorBrush = SolidColor(TrenchrColors.White),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSubmitWatchWallet() }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (watchWalletQuery.isNotBlank() && !isLoadingWatchWallet) {
                                            TrenchrColors.White
                                        } else {
                                            TrenchrColors.Surface2
                                        },
                                    )
                                    .clickable(
                                        enabled = watchWalletQuery.isNotBlank() && !isLoadingWatchWallet,
                                        role = Role.Button,
                                        onClick = onSubmitWatchWallet,
                                    )
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLoadingWatchWallet) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = TrenchrColors.White,
                                        strokeWidth = 1.6.dp,
                                    )
                                } else {
                                    Text(
                                        text = "Watch",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (watchWalletQuery.isNotBlank()) TrenchrColors.Black else TrenchrColors.TextMuted,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LIVE_WATCH_PRESETS.forEach { (label, addr) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(TrenchrColors.Black)
                                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isLoadingWatchWallet, role = Role.Button) {
                                            onWatchPresetWallet(addr)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TrenchrColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (!watchWalletError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = watchWalletError,
                                style = MaterialTheme.typography.bodySmall,
                                color = TrenchrColors.MarketRed,
                            )
                        }
                    }
                }

                if (watchedPortfolio != null) {
                    item {
                        WatchedPortfolioCard(
                            portfolio = watchedPortfolio,
                            onClear = onClearWatchedWallet,
                        )
                    }
                    if (watchedPortfolio.holdings.isNotEmpty()) {
                        itemsIndexed(
                            items = watchedPortfolio.holdings.take(15),
                            key = { idx, h -> "watch_${h.mint}_$idx" },
                            contentType = { _, _ -> "watch_holding" },
                        ) { _, holding ->
                            HoldingRow(
                                holding = holding,
                                showSellButton = false,
                                onClick = { onHoldingClick(holding) },
                                onSellClick = {},
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = TrenchrColors.Hairline,
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Powered by CoinGecko API",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayIdentity,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TrenchrColors.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (skrDomain != null) {
                                    Text(
                                        text = Formatters.shortAddress(walletAddress),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TrenchrColors.TextMuted,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (hasSgt) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(TrenchrColors.Surface2)
                                        .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(99.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(TrenchrColors.MarketGreen),
                                    )
                                    Text(
                                        text = "Seeker SGT · Unlimited",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TrenchrColors.White,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(TrenchrColors.Surface1)
                                        .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(99.dp))
                                        .clickable(enabled = !isBusy, role = Role.Button, onClick = onVerifySeeker)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (isBusy) "Verifying..." else "Verify Seeker",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TrenchrColors.White,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Total balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrenchrColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatPortfolioUsd(totalBalance),
                            style = MaterialTheme.typography.displaySmall,
                            color = TrenchrColors.White,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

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
                                style = MaterialTheme.typography.bodySmall,
                                color = TrenchrColors.TextSecondary,
                            )
                        }
                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = TrenchrColors.MarketRed,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                    Text(
                        text = "Holdings",
                        style = MaterialTheme.typography.titleSmall,
                        color = TrenchrColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }

                if (holdings.isEmpty() && !isLoadingPortfolio) {
                    item {
                        Text(
                            text = "No Solana token balances found for this wallet.",
                            style = MaterialTheme.typography.bodyMedium,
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
                            showSellButton = true,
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

                item {
                    Text(
                        text = "Powered by CoinGecko API",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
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
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = TrenchrColors.White,
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Close settings" }
                            .clickable(role = Role.Button) { showSettings = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Network",
                    style = MaterialTheme.typography.bodySmall,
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
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) TrenchrColors.White else TrenchrColors.Black)
                                .border(
                                    0.5.dp,
                                    if (selected) TrenchrColors.White else TrenchrColors.Hairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable(role = Role.RadioButton) { onSelectCluster(id) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                            )
                        }
                    }
                }

                if (walletAddress != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TrenchrColors.SecondaryButton)
                            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                showSettings = false
                                onDisconnectWallet()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Disconnect wallet",
                            style = MaterialTheme.typography.labelLarge,
                            color = TrenchrColors.MarketRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletAvailabilityPill(availability: WalletAvailability) {
    val (label, dotColor) = when (availability) {
        WalletAvailability.CERTIFIED -> "Seeker Seed Vault detected" to TrenchrColors.MarketGreen
        WalletAvailability.OTHER -> "Solana wallet detected" to TrenchrColors.MarketGreen
        WalletAvailability.NONE -> "Watch Mode ready" to TrenchrColors.TextMuted
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(TrenchrColors.Black)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TrenchrColors.TextSecondary,
        )
    }
}

@Composable
private fun WatchedPortfolioCard(
    portfolio: WalletPortfolio,
    onClear: () -> Unit,
) {
    val label = portfolio.skrDomain ?: Formatters.shortAddress(portfolio.address)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Watch mode · $label",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TrenchrColors.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (portfolio.skrDomain != null) {
                    Text(
                        text = Formatters.shortAddress(portfolio.address),
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = "Clear watched wallet" }
                    .clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = Formatters.formatPortfolioUsd(portfolio.totalBalanceUsd),
            style = MaterialTheme.typography.displaySmall,
            color = TrenchrColors.White,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TrenchrColors.Black)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PnlMetricCell(
                label = "Realized PnL",
                value = portfolio.realizedPnlUsd,
                modifier = Modifier.weight(1f),
            )
            PnlMetricCell(
                label = "Unrealized PnL",
                value = portfolio.unrealizedPnlUsd,
                modifier = Modifier.weight(1f),
            )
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
            style = MaterialTheme.typography.labelSmall,
            color = TrenchrColors.TextMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = Formatters.formatSignedCompactUsd(value),
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
    }
}

@Composable
private fun HoldingRow(
    holding: WalletHolding,
    showSellButton: Boolean,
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
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                style = MaterialTheme.typography.titleMedium,
                color = TrenchrColors.White,
                maxLines = 1,
            )
            val subtitle = buildString {
                append("${Formatters.formatTokenAmount(holding.balance)} ${holding.symbol}")
                if (holding.averageBuyPriceUsd != null && holding.averageBuyPriceUsd > 0.0) {
                    append(" · Avg ${Formatters.formatPriceUsd(holding.averageBuyPriceUsd)}")
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TrenchrColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatPortfolioUsd(holding.valueUsd),
                style = MaterialTheme.typography.titleMedium,
                color = TrenchrColors.White,
            )
            Text(
                text = Formatters.formatSignedPercent(change),
                style = MaterialTheme.typography.labelMedium,
                color = deltaColor,
            )
        }
        if (showSellButton) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TrenchrColors.SecondaryButton)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onSellClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sell",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrenchrColors.White,
                )
            }
        }
    }
}
