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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.MarketToken
import sh.kakarot.trenchr.domain.SwapQuote
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapModalSheet(
    token: MarketToken,
    solAmountText: String,
    slippageBps: Int,
    quote: SwapQuote?,
    isQuoting: Boolean,
    isSubmitting: Boolean,
    walletConnected: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSolAmountChange: (String) -> Unit,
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
            solAmountText = solAmountText,
            slippageBps = slippageBps,
            quote = quote,
            isQuoting = isQuoting,
            isSubmitting = isSubmitting,
            walletConnected = walletConnected,
            statusMessage = statusMessage,
            errorMessage = errorMessage,
            onSolAmountChange = onSolAmountChange,
            onSelectSlippage = onSelectSlippage,
            onExecuteSwap = onExecuteSwap,
            onDismiss = onDismiss,
        )
    }
}

@Composable
fun SwapSheetBody(
    token: MarketToken,
    solAmountText: String,
    slippageBps: Int,
    quote: SwapQuote?,
    isQuoting: Boolean,
    isSubmitting: Boolean,
    walletConnected: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onSolAmountChange: (String) -> Unit,
    onSelectSlippage: (Int) -> Unit,
    onExecuteSwap: () -> Unit,
    onDismiss: () -> Unit,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokenLogo(imageUrl = token.imageUrl, symbol = token.symbol, size = 26.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Buy ${token.symbol}",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrenchrColors.White,
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Input box (Pay SOL or USDC when buying SOL)
        val paySymbol = if (token.mint == "So11111111111111111111111111111111111111112") "USDC" else "SOL"
        val presets = if (paySymbol == "USDC") listOf("10", "50", "100", "250") else listOf("0.1", "0.5", "1", "2")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TrenchrColors.Black)
                .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Text(
                text = "You pay",
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.TextMuted,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicTextField(
                    value = solAmountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) onSolAmountChange(filtered)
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    val active = solAmountText == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) TrenchrColors.White else TrenchrColors.Surface2)
                            .clickable { onSolAmountChange(preset) }
                            .padding(vertical = 7.dp),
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
                        Formatters.formatSwapOutput(quote.outAmount, token.decimals)
                    } else {
                        "--"
                    },
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    color = TrenchrColors.White,
                )
                Text(
                    text = token.symbol,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Route & slippage summary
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
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) TrenchrColors.White else TrenchrColors.Surface2)
                            .clickable { onSelectSlippage(bps) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = label,
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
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

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (quote != null && !isSubmitting) TrenchrColors.White else TrenchrColors.Surface2)
                .clickable(enabled = quote != null && !isSubmitting, onClick = onExecuteSwap),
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
                    text = if (walletConnected) "Swap now" else "Connect wallet & swap",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (quote != null) TrenchrColors.Black else TrenchrColors.TextMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlertModalSheet(
    token: MarketToken,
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
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Set ${token.symbol} alert",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrenchrColors.White,
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    CloseGlyphIcon(color = TrenchrColors.TextSecondary, size = 16.dp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AlertType.entries.forEach { type ->
                    val selected = type == selectedType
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
                            .clickable { selectedType = type }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = type.label,
                            fontFamily = GeistFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (selected) TrenchrColors.Black else TrenchrColors.TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                                .clip(RoundedCornerShape(8.dp))
                                .background(TrenchrColors.Surface2)
                                .clickable {
                                    val base = if (selectedType == AlertType.LIQUIDITY_DROP) {
                                        token.liquidityUsd
                                    } else {
                                        token.priceUsd
                                    }
                                    targetText = formatInputNumber(base * mult)
                                }
                                .padding(vertical = 7.dp),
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

            Spacer(modifier = Modifier.height(16.dp))

            val parsedTarget = targetText.toDoubleOrNull()
            val valid = parsedTarget != null && parsedTarget > 0.0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (valid) TrenchrColors.White else TrenchrColors.Surface2)
                    .clickable(enabled = valid) {
                        if (parsedTarget != null) onSaveAlert(selectedType, parsedTarget)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Save alert",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (valid) TrenchrColors.Black else TrenchrColors.TextMuted,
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
