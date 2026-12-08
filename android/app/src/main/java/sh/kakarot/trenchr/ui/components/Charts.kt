package sh.kakarot.trenchr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlin.math.roundToInt
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.OhlcvCandle
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors
import sh.kakarot.trenchr.util.Haptics

@Composable
fun TokenLogo(
    imageUrl: String?,
    symbol: String,
    size: Dp = 36.dp,
) {
    val cleanSymbol = symbol.trim().take(2).uppercase().ifBlank { "?" }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(TrenchrColors.Surface2)
            .border(0.5.dp, TrenchrColors.Hairline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = symbol,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                loading = {
                    TokenInitialFallback(cleanSymbol, size)
                },
                error = {
                    TokenInitialFallback(cleanSymbol, size)
                },
            )
        } else {
            TokenInitialFallback(cleanSymbol, size)
        }
    }
}

@Composable
private fun TokenInitialFallback(label: String, size: Dp) {
    Text(
        text = label,
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (size.value * 0.34f).sp,
        color = TrenchrColors.TextSecondary,
    )
}

@Composable
fun MiniSparkline(
    points: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isPositive) TrenchrColors.MarketGreen else TrenchrColors.MarketRed
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: return@Canvas
        val maxVal = points.maxOrNull() ?: return@Canvas
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: (maxVal * 0.01).coerceAtLeast(1e-12)
        val padY = size.height * 0.14f
        val drawH = size.height - padY * 2f
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val path = Path()
        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val norm = ((value - minVal) / span).toFloat().coerceIn(0f, 1f)
            val y = size.height - padY - norm * drawH
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun BuySellBar(
    buyRatio: Double,
    modifier: Modifier = Modifier,
) {
    val buyFrac = buyRatio.toFloat().coerceIn(0.05f, 0.95f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(TrenchrColors.Surface2),
    ) {
        Box(
            modifier = Modifier
                .weight(buyFrac)
                .fillMaxHeight()
                .background(TrenchrColors.MarketGreen),
        )
        Box(
            modifier = Modifier
                .weight(1f - buyFrac)
                .fillMaxHeight()
                .background(TrenchrColors.MarketRed),
        )
    }
}

/**
 * Pure OKX / Apple Stocks interactive Canvas OHLCV price chart.
 * Strictly plots actual OHLCV price range without external Y-axis distortion,
 * with smooth finger touch-scrubbing and subtle Android haptic ticks across candles.
 */
@Composable
fun InteractiveOhlcvChart(
    candles: List<OhlcvCandle>,
    scrubIndex: Int?,
    onScrubChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var lastTickIndex by remember { mutableIntStateOf(-1) }

    val closes = remember(candles) { candles.map { it.close } }
    val isUp = remember(closes) {
        if (closes.size >= 2) closes.last() >= closes.first() else true
    }
    val lineColor = if (isUp) TrenchrColors.MarketGreen else TrenchrColors.MarketRed

    fun resolveIndex(x: Float, width: Float): Int {
        if (candles.isEmpty() || width <= 0f) return 0
        val fraction = (x / width).coerceIn(0f, 1f)
        return (fraction * (candles.size - 1)).roundToInt().coerceIn(0, candles.lastIndex)
    }

    val chartSummary = remember(closes) {
        val last = closes.lastOrNull()?.let { Formatters.formatPriceUsd(it) } ?: "unavailable"
        "Interactive price chart, current price $last. Drag horizontally to inspect timestamps."
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics { contentDescription = chartSummary }
            .pointerInput(candles) {
                detectTapGestures(
                    onPress = { offset ->
                        if (candles.isNotEmpty()) {
                            val idx = resolveIndex(offset.x, size.width.toFloat())
                            if (idx != lastTickIndex) {
                                Haptics.tick(context)
                                lastTickIndex = idx
                            }
                            onScrubChange(idx)
                            tryAwaitRelease()
                            lastTickIndex = -1
                            onScrubChange(null)
                        }
                    },
                )
            }
            .pointerInput(candles) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (candles.isNotEmpty()) {
                            val idx = resolveIndex(offset.x, size.width.toFloat())
                            lastTickIndex = idx
                            Haptics.tick(context)
                            onScrubChange(idx)
                        }
                    },
                    onDragEnd = {
                        lastTickIndex = -1
                        onScrubChange(null)
                    },
                    onDragCancel = {
                        lastTickIndex = -1
                        onScrubChange(null)
                    },
                    onHorizontalDrag = { change, _ ->
                        if (candles.isNotEmpty()) {
                            val idx = resolveIndex(change.position.x, size.width.toFloat())
                            if (idx != lastTickIndex) {
                                Haptics.tick(context)
                                lastTickIndex = idx
                                onScrubChange(idx)
                            }
                        }
                    },
                )
            },
    ) {
        if (closes.size < 2) return@Canvas

        val minPrice = closes.minOrNull() ?: return@Canvas
        val maxPrice = closes.maxOrNull() ?: return@Canvas
        val span = (maxPrice - minPrice).takeIf { it > 0.0 } ?: (maxPrice * 0.01).coerceAtLeast(1e-12)
        val padX = 10.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 14.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val usableH = size.height - topPad - bottomPad
        val stepX = usableW / (closes.size - 1).coerceAtLeast(1)

        fun xFor(idx: Int): Float = padX + idx * stepX
        fun yFor(price: Double): Float {
            val norm = ((price - minPrice) / span).toFloat().coerceIn(0f, 1f)
            return size.height - bottomPad - norm * usableH
        }

        // Subtle opening price hairline baseline
        val openY = yFor(closes.first())
        drawLine(
            color = Color(0x22FFFFFF),
            start = Offset(padX, openY),
            end = Offset(size.width - padX, openY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)),
        )

        val linePath = Path()
        val fillPath = Path()
        closes.forEachIndexed { idx, price ->
            val x = xFor(idx)
            val y = yFor(price)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(xFor(closes.lastIndex), size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.16f), Color.Transparent),
                startY = topPad,
                endY = size.height,
            ),
        )

        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        if (scrubIndex != null && scrubIndex in closes.indices) {
            val sx = xFor(scrubIndex)
            val sy = yFor(closes[scrubIndex])
            drawLine(
                color = Color(0x66FFFFFF),
                start = Offset(sx, 0f),
                end = Offset(sx, size.height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            drawCircle(
                color = lineColor.copy(alpha = 0.30f),
                radius = 9.dp.toPx(),
                center = Offset(sx, sy),
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(sx, sy),
            )
        } else {
            val ex = xFor(closes.lastIndex)
            val ey = yFor(closes.last())
            drawCircle(
                color = lineColor.copy(alpha = 0.28f),
                radius = 6.dp.toPx(),
                center = Offset(ex, ey),
            )
            drawCircle(
                color = lineColor,
                radius = 3.dp.toPx(),
                center = Offset(ex, ey),
            )
        }
    }
}
