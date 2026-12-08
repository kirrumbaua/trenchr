package sh.kakarot.trenchr.ui.screens

import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.TrenchrViewModel
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.ContractSafety
import sh.kakarot.trenchr.domain.ExitLiquidityRadar
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.GuardLevel
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.SwapGuardEvaluator
import sh.kakarot.trenchr.domain.SwapGuardResult
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.domain.SwapSide
import sh.kakarot.trenchr.domain.WalletHolding
import sh.kakarot.trenchr.domain.WalletPortfolio
import sh.kakarot.trenchr.ui.components.AlertTriangleIcon
import sh.kakarot.trenchr.ui.components.ChevronRightIcon
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.ShieldCheckIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors
import sh.kakarot.trenchr.util.Haptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapModalSheet(
    token: MarketToken,
    exitRadar: ExitLiquidityRadar = ExitLiquidityRadar(),
    safety: ContractSafety = ContractSafety(),
    swapSide: SwapSide,
    amountText: String,
    heldBalance: Double?,
    slippageBps: Int,
    quote: SwapQuote?,
    isQuoting: Boolean,
    isSubmitting: Boolean,
    walletConnected: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSelectSide: (SwapSide) -> Unit,
    onAmountChange: (String) -> Unit,
    onSelectSlippage: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TrenchrColors.Surface1,
        dragHandle = null,
    ) {
        SwapSheetBody(
            token = token,
            exitRadar = exitRadar,
            safety = safety,
            swapSide = swapSide,
            amountText = amountText,
            heldBalance = heldBalance,
            slippageBps = slippageBps,
            quote = quote,
            isQuoting = isQuoting,
            isSubmitting = isSubmitting,
            walletConnected = walletConnected,
            statusMessage = statusMessage,
            errorMessage = errorMessage,
            onSelectSide = onSelectSide,
            onAmountChange = onAmountChange,
            onSelectSlippage = onSelectSlippage,
            onExecuteSwap = onExecuteSwap,
            onDismiss = onDismiss,
        )
    }
}

@Composable
fun SwapSheetBody(
    token: MarketToken,
    exitRadar: ExitLiquidityRadar = ExitLiquidityRadar(),
    safety: ContractSafety = ContractSafety(),
    swapSide: SwapSide,
    amountText: String,
    heldBalance: Double?,
    slippageBps: Int,
    quote: SwapQuote?,
    isQuoting: Boolean,
    isSubmitting: Boolean,
    walletConnected: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSelectSide: (SwapSide) -> Unit,
    onAmountChange: (String) -> Unit,
    onSelectSlippage: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isSolToken = token.mint == TrenchrViewModel.SOL_MINT
    val quoteAssetSymbol = if (isSolToken) "USDC" else "SOL"
    val quoteAssetDecimals = if (isSolToken) 6 else 9

    val paySymbol = if (swapSide == SwapSide.BUY) quoteAssetSymbol else token.symbol
    val receiveSymbol = if (swapSide == SwapSide.BUY) token.symbol else quoteAssetSymbol
    val receiveDecimals = if (swapSide == SwapSide.BUY) token.decimals else quoteAssetDecimals

    val guard = remember(exitRadar, safety, quote, swapSide) {
        if (swapSide == SwapSide.BUY) {
            SwapGuardEvaluator.evaluate(exitRadar, safety, quote)
        } else {
            // When selling, only flag execution price impact (not buy-side contract entry risk)
            SwapGuardEvaluator.evaluate(ExitLiquidityRadar(), ContractSafety(), quote)
        }
    }

    LaunchedEffect(guard.level, guard.requiresWarningHaptic, swapSide) {
        if (guard.requiresWarningHaptic) {
            Haptics.warning(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TrenchrColors.Surface1)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenLogo(imageUrl = token.imageUrl, symbol = token.symbol, size = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${swapSide.label} ${token.symbol}",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrenchrColors.White,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = "Close swap sheet" }
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pre-swap Swap Guard banner (CoinGecko Onchain security + Exit-Liquidity Radar + Jupiter impact)
        SwapGuardBanner(guard = guard)

        Spacer(modifier = Modifier.height(12.dp))

        // Crisp monochrome Buy | Sell segmented switch (>=48dp touch height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(TrenchrColors.Black)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SwapSide.entries.forEach { side ->
                val active = side == swapSide
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) TrenchrColors.White else TrenchrColors.Black)
                        .clickable(role = Role.Tab) { onSelectSide(side) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = side.label,
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (active) TrenchrColors.Black else TrenchrColors.TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Input box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TrenchrColors.Black)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "You pay",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                if (swapSide == SwapSide.SELL && heldBalance != null && heldBalance > 0.0) {
                    Text(
                        text = "Bal ${Formatters.formatTokenAmount(heldBalance)} ${token.symbol}",
                        fontFamily = GeistFamily,
                        fontSize = 12.sp,
                        color = TrenchrColors.TextSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) onAmountChange(filtered)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        fontFeatureSettings = "tnum",
                        color = TrenchrColors.White,
                    ),
                    cursorBrush = SolidColor(TrenchrColors.White),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = paySymbol,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.White,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (swapSide == SwapSide.BUY) {
                val buyPresets = if (paySymbol == "USDC") {
                    listOf("10", "50", "100", "250")
                } else {
                    listOf("0.1", "0.5", "1", "2")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    buyPresets.forEach { preset ->
                        val active = amountText == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TrenchrColors.White else TrenchrColors.Surface2)
                                .clickable(role = Role.Button) { onAmountChange(preset) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (paySymbol == "USDC") "$$preset" else "$preset SOL",
                                fontFamily = GeistFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (active) TrenchrColors.Black else TrenchrColors.TextSecondary,
                            )
                        }
                    }
                }
            } else {
                val pctPresets = listOf("25%" to 0.25, "50%" to 0.50, "75%" to 0.75, "100%" to 1.0)
                val baseBal = (heldBalance ?: 0.0).takeIf { it > 0.0 }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pctPresets.forEach { (label, frac) ->
                        val targetAmount = baseBal?.let { formatInputNumber(it * frac) }
                        val active = targetAmount != null && amountText == targetAmount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TrenchrColors.White else TrenchrColors.Surface2)
                                .clickable(enabled = targetAmount != null, role = Role.Button) {
                                    if (targetAmount != null) onAmountChange(targetAmount)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontFamily = GeistFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = when {
                                    active -> TrenchrColors.Black
                                    targetAmount != null -> TrenchrColors.TextSecondary
                                    else -> TrenchrColors.TextMuted
                                },
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Output estimate box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TrenchrColors.Black)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "You receive",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                if (isQuoting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 1.5.dp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (quote != null) {
                        Formatters.formatSwapOutput(quote.outAmount, receiveDecimals)
                    } else {
                        "--"
                    },
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = TrenchrColors.White,
                )
                Text(
                    text = receiveSymbol,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Route & slippage summary (>=44dp touch chips)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Slippage",
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.TextSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(50 to "0.5%", 100 to "1%", 200 to "2%").forEach { (bps, label) ->
                    val selected = slippageBps == bps
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) TrenchrColors.White else TrenchrColors.Surface2)
                            .clickable(role = Role.RadioButton) { onSelectSlippage(bps) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                        )
                    }
                }
            }
        }

        if (quote != null) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Route",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                Text(
                    text = quote.routeLabels.ifEmpty { listOf("Jupiter") }.joinToString(" > "),
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Price impact",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                val highImpact = quote.priceImpactPct >= 3.0
                Text(
                    text = String.format(Locale.US, "%.2f%%", quote.priceImpactPct),
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = if (highImpact) TrenchrColors.MarketRed else TrenchrColors.TextSecondary,
                )
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = statusMessage,
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.MarketGreen,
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

        Spacer(modifier = Modifier.height(14.dp))

        val ctaBackground = when {
            quote == null || isSubmitting -> TrenchrColors.Surface2
            guard.level == GuardLevel.DANGER -> TrenchrColors.MarketRed
            else -> TrenchrColors.White
        }
        val ctaForeground = when {
            quote == null -> TrenchrColors.TextMuted
            guard.level == GuardLevel.DANGER -> TrenchrColors.White
            else -> TrenchrColors.Black
        }
        val ctaLabel = when {
            !walletConnected -> "Connect wallet & ${swapSide.label.lowercase()}"
            guard.level == GuardLevel.DANGER -> "Proceed anyway · ${swapSide.label} ${token.symbol}"
            else -> "${swapSide.label} ${token.symbol} now"
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ctaBackground)
                .clickable(enabled = quote != null && !isSubmitting, role = Role.Button, onClick = onExecuteSwap),
            contentAlignment = Alignment.Center,
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = TrenchrColors.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = ctaLabel,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = ctaForeground,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Quotes via Jupiter · Market & security data powered by CoinGecko API",
            fontFamily = GeistFamily,
            fontSize = 11.sp,
            color = TrenchrColors.TextMuted,
        )
    }
}

@Composable
private fun SwapGuardBanner(guard: SwapGuardResult) {
    val accentColor = when (guard.level) {
        GuardLevel.SAFE -> TrenchrColors.MarketGreen
        GuardLevel.CAUTION -> TrenchrColors.MarketAmber
        GuardLevel.DANGER -> TrenchrColors.MarketRed
    }
    val borderColor = when (guard.level) {
        GuardLevel.SAFE -> TrenchrColors.Hairline
        GuardLevel.CAUTION -> TrenchrColors.MarketAmber.copy(alpha = 0.45f)
        GuardLevel.DANGER -> TrenchrColors.MarketRed.copy(alpha = 0.55f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TrenchrColors.Black)
            .border(0.75.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (guard.level == GuardLevel.SAFE) {
                ShieldCheckIcon(color = accentColor, size = 16.dp)
            } else {
                AlertTriangleIcon(color = accentColor, size = 16.dp)
            }
            Text(
                text = guard.title,
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = accentColor,
            )
        }
        guard.reasons.take(3).forEach { reason ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• $reason",
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = TrenchrColors.TextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlertModalSheet(
    token: MarketToken,
    activeAlertsCount: Int = 0,
    hasSgt: Boolean = false,
    onArmExitGuard: () -> Unit,
    onSaveAlert: (AlertType, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(AlertType.TAKE_PROFIT) }
    var targetText by remember(selectedType) {
        val suggested = when (selectedType) {
            AlertType.TAKE_PROFIT -> token.priceUsd * 1.25
            AlertType.STOP_LOSS -> token.priceUsd * 0.85
            AlertType.LIQUIDITY_DROP -> (token.liquidityUsd * 0.70).coerceAtLeast(10_000.0)
        }
        mutableStateOf(formatInputNumber(suggested))
    }

    val canAddSingle = AlertEvaluator.canAddAlerts(activeAlertsCount, incomingCount = 1, hasSgt = hasSgt)
    val canAddBundle = AlertEvaluator.canAddAlerts(activeAlertsCount, incomingCount = 3, hasSgt = hasSgt)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Guard ${token.symbol}",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrenchrColors.White,
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Close alert sheet" }
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
                }
            }

            // Seeker SGT slot entitlement status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TrenchrColors.Black)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (hasSgt) {
                        "Seeker SGT verified · Unlimited alert slots"
                    } else {
                        "Alert slots: $activeAlertsCount / ${AlertEvaluator.STANDARD_MAX_ALERTS} active"
                    },
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (hasSgt) TrenchrColors.MarketGreen else TrenchrColors.TextSecondary,
                )
                if (!hasSgt) {
                    Text(
                        text = "SGT = Unlimited",
                        fontFamily = GeistFamily,
                        fontSize = 11.sp,
                        color = TrenchrColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Featured 1-Tap AFK Exit Guard bundle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrenchrColors.Black)
                    .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "1-Tap Exit Guard",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = TrenchrColors.White,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (canAddBundle) {
                            "Arms +50% TP, -20% SL, and -25% pool rug alert"
                        } else {
                            "Needs 3 free slots or Seeker SGT verification"
                        },
                        fontFamily = GeistFamily,
                        fontSize = 12.sp,
                        color = if (canAddBundle) TrenchrColors.TextSecondary else TrenchrColors.MarketAmber,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canAddBundle) TrenchrColors.White else TrenchrColors.Surface2)
                        .clickable(enabled = canAddBundle, role = Role.Button, onClick = onArmExitGuard)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Arm",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (canAddBundle) TrenchrColors.Black else TrenchrColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Custom alert",
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AlertType.entries.forEach { type ->
                    val selected = type == selectedType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) TrenchrColors.White else TrenchrColors.Black)
                            .border(
                                0.5.dp,
                                if (selected) TrenchrColors.White else TrenchrColors.Hairline,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable(role = Role.Tab) { selectedType = type }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = type.label,
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrenchrColors.Black)
                    .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                val baselineLabel = if (selectedType == AlertType.LIQUIDITY_DROP) {
                    "Current pool depth: ${Formatters.formatCompactUsd(token.liquidityUsd)}"
                } else {
                    "Current price: ${Formatters.formatPriceUsd(token.priceUsd)}"
                }
                Text(
                    text = baselineLabel,
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$",
                        fontFamily = GeistFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        color = TrenchrColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    BasicTextField(
                        value = targetText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) targetText = clean
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            fontFeatureSettings = "tnum",
                            color = TrenchrColors.White,
                        ),
                        cursorBrush = SolidColor(TrenchrColors.White),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                val presets = when (selectedType) {
                    AlertType.TAKE_PROFIT -> listOf("+25%" to 1.25, "+50%" to 1.50, "+100%" to 2.0)
                    AlertType.STOP_LOSS -> listOf("-15%" to 0.85, "-25%" to 0.75, "-40%" to 0.60)
                    AlertType.LIQUIDITY_DROP -> listOf("-20%" to 0.80, "-35%" to 0.65, "-50%" to 0.50)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { (label, mult) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(TrenchrColors.Surface2)
                                .clickable(role = Role.Button) {
                                    val base = if (selectedType == AlertType.LIQUIDITY_DROP) {
                                        token.liquidityUsd
                                    } else {
                                        token.priceUsd
                                    }
                                    targetText = formatInputNumber(base * mult)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontFamily = GeistFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = TrenchrColors.TextSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val parsedTarget = targetText.toDoubleOrNull()
            val valid = parsedTarget != null && parsedTarget > 0.0 && canAddSingle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (valid) TrenchrColors.SecondaryButton else TrenchrColors.Black)
                    .border(0.5.dp, TrenchrColors.HairlineStrong, RoundedCornerShape(12.dp))
                    .clickable(enabled = valid, role = Role.Button) {
                        if (parsedTarget != null) onSaveAlert(selectedType, parsedTarget)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (canAddSingle) {
                        "Save custom alert"
                    } else {
                        "3-slot limit reached · Verify Seeker SGT"
                    },
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = if (valid) TrenchrColors.White else TrenchrColors.TextMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletXRayModalSheet(
    traderAddress: String,
    portfolio: WalletPortfolio?,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectHolding: (WalletHolding) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TrenchrColors.Surface1,
        dragHandle = null,
    ) {
        WalletXRaySheetBody(
            traderAddress = traderAddress,
            portfolio = portfolio,
            isLoading = isLoading,
            errorMessage = errorMessage,
            onSelectHolding = onSelectHolding,
            onDismiss = onDismiss,
        )
    }
}

@Composable
fun WalletXRaySheetBody(
    traderAddress: String,
    portfolio: WalletPortfolio?,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectHolding: (WalletHolding) -> Unit,
    onDismiss: () -> Unit,
) {
    val title = portfolio?.skrDomain ?: Formatters.shortAddress(traderAddress)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TrenchrColors.Surface1)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trader bags",
                    fontFamily = GeistFamily,
                    fontSize = 11.sp,
                    color = TrenchrColors.TextMuted,
                )
                Text(
                    text = title,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrenchrColors.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = "Close trader wallet sheet" }
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 18.dp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading && portfolio == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 2.dp,
                    )
                }
            }
            errorMessage != null && portfolio == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = errorMessage,
                        fontFamily = GeistFamily,
                        fontSize = 13.sp,
                        color = TrenchrColors.TextSecondary,
                    )
                }
            }
            portfolio != null -> {
                // Summary bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrenchrColors.Black)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Solana balance",
                            fontFamily = GeistFamily,
                            fontSize = 11.sp,
                            color = TrenchrColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = Formatters.formatCompactUsd(portfolio.totalBalanceUsd),
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = TrenchrColors.White,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Realized PnL",
                            fontFamily = GeistFamily,
                            fontSize = 11.sp,
                            color = TrenchrColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val pnlColor = when {
                            portfolio.realizedPnlUsd == null -> TrenchrColors.TextSecondary
                            portfolio.realizedPnlUsd >= 0.0 -> TrenchrColors.MarketGreen
                            else -> TrenchrColors.MarketRed
                        }
                        Text(
                            text = Formatters.formatSignedCompactUsd(portfolio.realizedPnlUsd),
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = pnlColor,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Top holdings (tap any token to inspect)",
                    fontFamily = GeistFamily,
                    fontSize = 12.sp,
                    color = TrenchrColors.TextMuted,
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (portfolio.holdings.isEmpty()) {
                    Text(
                        text = "No active token balances found.",
                        fontFamily = GeistFamily,
                        fontSize = 13.sp,
                        color = TrenchrColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                    ) {
                        itemsIndexed(
                            items = portfolio.holdings.take(15),
                            key = { idx, h -> "${h.mint}_$idx" },
                            contentType = { _, _ -> "xray_holding" },
                        ) { _, holding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { onSelectHolding(holding) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TokenLogo(
                                    imageUrl = holding.imageUrl,
                                    symbol = holding.symbol,
                                    size = 34.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = holding.symbol,
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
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
                                        fontFamily = GeistFamily,
                                        fontSize = 11.sp,
                                        color = TrenchrColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatCompactUsd(holding.valueUsd),
                                        fontFamily = GeistFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = TrenchrColors.White,
                                    )
                                    if (holding.priceChange24h != null) {
                                        Text(
                                            text = Formatters.formatSignedPercent(holding.priceChange24h),
                                            fontFamily = GeistFamily,
                                            fontSize = 11.sp,
                                            color = if (holding.priceChange24h >= 0.0) {
                                                TrenchrColors.MarketGreen
                                            } else {
                                                TrenchrColors.MarketRed
                                            },
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                ChevronRightIcon(color = TrenchrColors.TextMuted, size = 14.dp)
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Wallet balances & PnL powered by CoinGecko API",
                    fontFamily = GeistFamily,
                    fontSize = 11.sp,
                    color = TrenchrColors.TextMuted,
                )
            }
        }
    }
}

private fun formatInputNumber(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return "0"
    return when {
        value >= 100.0 -> String.format(Locale.US, "%.2f", value)
        value >= 1.0 -> String.format(Locale.US, "%.4f", value)
        value >= 0.001 -> String.format(Locale.US, "%.6f", value)
        else -> String.format(Locale.US, "%.8f", value)
    }
}
