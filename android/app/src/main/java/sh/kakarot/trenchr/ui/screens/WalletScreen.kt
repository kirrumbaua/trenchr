package sh.kakarot.trenchr.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solanamobile.seekerconnect.WalletAvailability
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.SearchGlyphIcon
import sh.kakarot.trenchr.ui.components.SettingsIcon
import sh.kakarot.trenchr.ui.components.SkeletonBar
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.components.TrenchrMark
import sh.kakarot.trenchr.ui.components.WalletHoldingsSkeleton
import sh.kakarot.trenchr.ui.components.rememberShimmerBrush
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

private val LIVE_WATCH_PRESETS = listOf(
    "Active trader" to "8dEk1NCgwiubVkGFR2sFFZjfnjHtunneJFydwZUFSSAN",
    "Top PnL whale" to "AgmLJBMDCqWynYnQiPCuj9ewsNNsBJXyzoUhD9LJzN51",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    walletAddress: String?,
    @Suppress("UNUSED_PARAMETER")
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
        // Minimal top bar — settings glyph optically flush with 16dp right margin
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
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

        when {
            walletAddress != null && portfolio == null && isLoadingPortfolio -> {
                ConnectedWalletLoadingBody()
            }
            walletAddress != null -> {
                ConnectedWalletBody(
                    walletAddress = walletAddress,
                    portfolio = portfolio,
                    skrDomain = skrDomain,
                    hasSgt = hasSgt,
                    isBusy = isBusy,
                    isLoadingPortfolio = isLoadingPortfolio,
                    statusNotice = statusNotice,
                    errorMessage = errorMessage,
                    onVerifySeeker = onVerifySeeker,
                    onHoldingClick = onHoldingClick,
                    onSellHoldingClick = onSellHoldingClick,
                )
            }
            watchedPortfolio != null -> {
                WatchedWalletFullBody(
                    portfolio = watchedPortfolio,
                    isBusy = isBusy,
                    onConnectWallet = onConnectWallet,
                    onClearWatchedWallet = onClearWatchedWallet,
                    onHoldingClick = onHoldingClick,
                )
            }
            isLoadingWatchWallet -> {
                WatchedWalletLoadingBody(
                    onClearWatchedWallet = onClearWatchedWallet,
                )
            }
            else -> {
                DisconnectedWalletBody(
                    isBusy = isBusy,
                    errorMessage = errorMessage,
                    watchWalletQuery = watchWalletQuery,
                    isLoadingWatchWallet = isLoadingWatchWallet,
                    watchWalletError = watchWalletError,
                    onConnectWallet = onConnectWallet,
                    onWatchWalletQueryChange = onWatchWalletQueryChange,
                    onSubmitWatchWallet = onSubmitWatchWallet,
                    onWatchPresetWallet = onWatchPresetWallet,
                )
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
                    // Optically flush with 18dp right content edge
                    Box(
                        modifier = Modifier
                            .offset(x = 15.dp)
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
                // Concentric radius: outer 12dp, 3dp padding -> inner 9dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.Black)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("mainnet" to "Mainnet", "devnet" to "Devnet").forEach { (id, label) ->
                        val selected = cluster == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) TrenchrColors.White else TrenchrColors.Black)
                                .clickable(role = Role.RadioButton) { onSelectCluster(id) }
                                .padding(vertical = 10.dp),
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

/**
 * Clean unboxed disconnected state directly on #000000:
 * centered mark, short 1-line copy, restrained 50dp Connect with Seeker button,
 * 0.5dp horizontal divider, then flat Watch a .skr or wallet input + 2 quiet inline chips.
 */
@Composable
private fun DisconnectedWalletBody(
    isBusy: Boolean,
    errorMessage: String?,
    watchWalletQuery: String,
    isLoadingWatchWallet: Boolean,
    watchWalletError: String?,
    onConnectWallet: () -> Unit,
    onWatchWalletQueryChange: (String) -> Unit,
    onSubmitWatchWallet: () -> Unit,
    onWatchPresetWallet: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(44.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrenchrColors.Surface1)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                TrenchrMark(size = 22.dp, color = TrenchrColors.White)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Connect Solana wallet",
                style = MaterialTheme.typography.titleLarge,
                color = TrenchrColors.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Trade via Seed Vault, resolve .skr, and unlock unlimited alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = TrenchrColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TrenchrColors.MarketRed,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            SeekerConnectActionButton(
                onClick = onConnectWallet,
                enabled = !isBusy,
                isBusy = isBusy,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Watch a .skr or wallet",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TrenchrColors.White,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Inspect live balances, PnL, and average entries without connecting.",
            style = MaterialTheme.typography.bodySmall,
            color = TrenchrColors.TextSecondary,
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Flat single input surface with concentric inner Watch button: outer 12dp, inset 4dp -> inner 8dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(TrenchrColors.Surface1)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                        fontSize = 14.sp,
                        fontFeatureSettings = "tnum",
                        color = TrenchrColors.White,
                    ),
                    cursorBrush = SolidColor(TrenchrColors.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitWatchWallet() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            val canSubmit = watchWalletQuery.isNotBlank() && !isLoadingWatchWallet
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (canSubmit) TrenchrColors.White else TrenchrColors.Surface2)
                    .clickable(enabled = canSubmit, role = Role.Button, onClick = onSubmitWatchWallet)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoadingWatchWallet) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 1.6.dp,
                    )
                } else {
                    Text(
                        text = "Watch",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (canSubmit) TrenchrColors.Black else TrenchrColors.TextMuted,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Two quiet inline preset chips underneath
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LIVE_WATCH_PRESETS.forEach { (label, addr) ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(8.dp))
                        .clickable(enabled = !isLoadingWatchWallet, role = Role.Button) {
                            onWatchPresetWallet(addr)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TrenchrColors.TextSecondary,
                        maxLines = 1,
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

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Powered by CoinGecko API",
            style = MaterialTheme.typography.labelSmall,
            color = TrenchrColors.TextMuted,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}

/**
 * Full flat hairline Wallet view when watching a .skr domain or Solana wallet.
 * Matches the connected wallet hierarchy cleanly: separate Watching label + address,
 * zero mid-dot bullet, compact Connect button, and optically right-aligned X flush with margin.
 */
@Composable
private fun WatchedWalletFullBody(
    portfolio: WalletPortfolio,
    isBusy: Boolean,
    onConnectWallet: () -> Unit,
    onClearWatchedWallet: () -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
) {
    val primaryIdentity = portfolio.skrDomain ?: Formatters.shortAddress(portfolio.address)
    val holdings = portfolio.holdings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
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
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Watching",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrenchrColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = primaryIdentity,
                            style = MaterialTheme.typography.titleMedium,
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

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TrenchrColors.White)
                            .clickable(enabled = !isBusy, role = Role.Button, onClick = onConnectWallet)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isBusy) "..." else "Connect",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TrenchrColors.Black,
                        )
                    }

                    // 48dp hit target offset right so the 16dp X glyph sits optically flush with 16dp edge
                    Box(
                        modifier = Modifier
                            .offset(x = 12.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Stop watching wallet" }
                            .clickable(role = Role.Button, onClick = onClearWatchedWallet),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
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
                    text = Formatters.formatPortfolioUsd(portfolio.totalBalanceUsd),
                    style = MaterialTheme.typography.displaySmall,
                    color = TrenchrColors.White,
                )

                Spacer(modifier = Modifier.height(14.dp))

                PnlStrip(
                    realizedPnlUsd = portfolio.realizedPnlUsd,
                    unrealizedPnlUsd = portfolio.unrealizedPnlUsd,
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
            Text(
                text = "Holdings",
                style = MaterialTheme.typography.titleSmall,
                color = TrenchrColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        if (holdings.isEmpty()) {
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
                key = { idx, h -> "watch_${h.mint}_$idx" },
                contentType = { _, _ -> "holding" },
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
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        item {
            Text(
                text = "Powered by CoinGecko API",
                style = MaterialTheme.typography.labelSmall,
                color = TrenchrColors.TextMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            )
        }
    }
}

/**
 * Uniform loading skeleton for WatchedWalletFullBody: only the top chrome X button stays real.
 */
@Composable
private fun WatchedWalletLoadingBody(
    onClearWatchedWallet: () -> Unit,
) {
    val brush = rememberShimmerBrush()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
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
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SkeletonBar(width = 56.dp, height = 10.dp, brush = brush)
                        Spacer(modifier = Modifier.height(6.dp))
                        SkeletonBar(width = 118.dp, height = 16.dp, brush = brush)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    SkeletonBar(width = 78.dp, height = 40.dp, brush = brush, radius = 10.dp)

                    // 48dp hit target offset right so the 16dp X glyph sits optically flush with 16dp edge
                    Box(
                        modifier = Modifier
                            .offset(x = 12.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Cancel wallet watch lookup" }
                            .clickable(role = Role.Button, onClick = onClearWatchedWallet),
                        contentAlignment = Alignment.Center,
                    ) {
                        CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                SkeletonBar(width = 78.dp, height = 12.dp, brush = brush)
                Spacer(modifier = Modifier.height(8.dp))
                SkeletonBar(width = 164.dp, height = 32.dp, brush = brush, radius = 6.dp)

                Spacer(modifier = Modifier.height(14.dp))

                PnlStripSkeleton()
            }

            HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                SkeletonBar(width = 68.dp, height = 14.dp, brush = brush)
            }
        }

        item {
            WalletHoldingsSkeleton(rowCount = 6, showSellButton = false)
        }
    }
}

/**
 * Uniform loading skeleton for ConnectedWalletBody while initial wallet portfolio loads.
 */
@Composable
private fun ConnectedWalletLoadingBody() {
    val brush = rememberShimmerBrush()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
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
                        SkeletonBar(width = 124.dp, height = 16.dp, brush = brush)
                        Spacer(modifier = Modifier.height(6.dp))
                        SkeletonBar(width = 88.dp, height = 10.dp, brush = brush)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SkeletonBar(width = 96.dp, height = 32.dp, brush = brush, radius = 99.dp)
                }

                Spacer(modifier = Modifier.height(18.dp))

                SkeletonBar(width = 78.dp, height = 12.dp, brush = brush)
                Spacer(modifier = Modifier.height(8.dp))
                SkeletonBar(width = 164.dp, height = 32.dp, brush = brush, radius = 6.dp)

                Spacer(modifier = Modifier.height(14.dp))

                PnlStripSkeleton()
            }

            HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                SkeletonBar(width = 68.dp, height = 14.dp, brush = brush)
            }
        }

        item {
            WalletHoldingsSkeleton(rowCount = 6, showSellButton = true)
        }
    }
}

@Composable
private fun PnlStripSkeleton() {
    val brush = rememberShimmerBrush()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBar(width = 68.dp, height = 10.dp, brush = brush)
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBar(width = 68.dp, height = 16.dp, brush = brush)
        }
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBar(width = 76.dp, height = 10.dp, brush = brush)
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBar(width = 68.dp, height = 16.dp, brush = brush)
        }
    }
}

@Composable
private fun ConnectedWalletBody(
    walletAddress: String,
    portfolio: WalletPortfolio?,
    skrDomain: String?,
    hasSgt: Boolean,
    isBusy: Boolean,
    isLoadingPortfolio: Boolean,
    statusNotice: String?,
    errorMessage: String?,
    onVerifySeeker: () -> Unit,
    onHoldingClick: (WalletHolding) -> Unit,
    onSellHoldingClick: (WalletHolding) -> Unit,
) {
    val displayIdentity = skrDomain ?: Formatters.shortAddress(walletAddress)
    val totalBalance = portfolio?.totalBalanceUsd ?: 0.0
    val holdings = portfolio?.holdings.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(TrenchrColors.Surface1)
                                .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Seeker SGT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TrenchrColors.MarketGreen,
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

                PnlStrip(
                    realizedPnlUsd = portfolio?.realizedPnlUsd,
                    unrealizedPnlUsd = portfolio?.unrealizedPnlUsd,
                )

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

        if (holdings.isEmpty()) {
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            )
        }
    }
}

/**
 * Restrained 50dp Connect with Seeker button matching Trenchr's primary CTA scale:
 * 12dp radius, 15sp SemiBold Geist label, 17dp geometric Seeker S mark, and 2dp less
 * padding on the leading icon side for optical balance (better-ui/surfaces.md).
 */
@Composable
private fun SeekerConnectActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) TrenchrColors.White else TrenchrColors.Surface2)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = TrenchrColors.Black,
                strokeWidth = 2.dp,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                SeekerMarkGlyph(color = TrenchrColors.Black, size = 17.dp)
                Text(
                    text = "Connect with Seeker",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.Black,
                )
            }
        }
    }
}

/** Clean 2dp-stroke Seeker S mark sized for 15sp SemiBold text (better-ui/icons.md). */
@Composable
private fun SeekerMarkGlyph(color: Color, size: Dp = 17.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val path = Path().apply {
            moveTo(w * 0.74f, h * 0.28f)
            cubicTo(w * 0.72f, h * 0.14f, w * 0.28f, h * 0.14f, w * 0.26f, h * 0.30f)
            cubicTo(w * 0.24f, h * 0.45f, w * 0.76f, h * 0.48f, w * 0.74f, h * 0.68f)
            cubicTo(w * 0.72f, h * 0.86f, w * 0.28f, h * 0.86f, w * 0.25f, h * 0.72f)
        }
        drawPath(path, color = color, style = stroke)
    }
}

@Composable
private fun PnlStrip(
    realizedPnlUsd: Double?,
    unrealizedPnlUsd: Double?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PnlMetricCell(
            label = "Realized PnL",
            value = realizedPnlUsd,
            modifier = Modifier.weight(1f),
        )
        PnlMetricCell(
            label = "Unrealized PnL",
            value = unrealizedPnlUsd,
            modifier = Modifier.weight(1f),
        )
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
