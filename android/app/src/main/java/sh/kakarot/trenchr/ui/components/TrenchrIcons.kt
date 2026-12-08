package sh.kakarot.trenchr.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Official Trenchr geometric chamfered T-channel mark in pure monochrome. */
@Composable
fun TrenchrMark(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 100f
        val sy = this.size.height / 100f

        val lintel = Path().apply {
            moveTo(12f * sx, 16f * sy)
            lineTo(88f * sx, 16f * sy)
            lineTo(82f * sx, 34f * sy)
            lineTo(12f * sx, 34f * sy)
            close()
        }
        val leftStem = Path().apply {
            moveTo(30f * sx, 44f * sy)
            lineTo(48f * sx, 44f * sy)
            lineTo(48f * sx, 86f * sy)
            lineTo(30f * sx, 86f * sy)
            close()
        }
        val rightFlank = Path().apply {
            moveTo(58f * sx, 44f * sy)
            lineTo(76f * sx, 44f * sy)
            lineTo(70f * sx, 66f * sy)
            lineTo(58f * sx, 66f * sy)
            close()
        }
        drawPath(lintel, color = color)
        drawPath(leftStem, color = color)
        drawPath(rightFlank, color = color)
    }
}

/** Custom thin 1.75dp stroke icons matching OKX / Apple / Linear monochrome restraint. */
@Composable
fun MarketsNavIcon(color: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.70f)
            lineTo(w * 0.36f, h * 0.44f)
            lineTo(w * 0.56f, h * 0.58f)
            lineTo(w * 0.88f, h * 0.24f)
        }
        drawPath(path, color = color, style = stroke)
        val tip = Path().apply {
            moveTo(w * 0.68f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.24f)
            lineTo(w * 0.88f, h * 0.44f)
        }
        drawPath(tip, color = color, style = stroke)
    }
}

@Composable
fun AlertsNavIcon(color: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = this.size.width
        val h = this.size.height
        val bell = Path().apply {
            moveTo(w * 0.20f, h * 0.68f)
            lineTo(w * 0.26f, h * 0.60f)
            lineTo(w * 0.26f, h * 0.42f)
            cubicTo(w * 0.26f, h * 0.22f, w * 0.74f, h * 0.22f, w * 0.74f, h * 0.42f)
            lineTo(w * 0.74f, h * 0.60f)
            lineTo(w * 0.80f, h * 0.68f)
            close()
        }
        drawPath(bell, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(w * 0.42f, h * 0.82f),
            end = Offset(w * 0.58f, h * 0.82f),
            strokeWidth = 1.75.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun WalletNavIcon(color: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw),
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.58f, h * 0.42f),
            size = Size(w * 0.28f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = sw),
        )
        drawCircle(
            color = color,
            radius = sw * 0.55f,
            center = Offset(w * 0.68f, h * 0.51f),
        )
    }
}

@Composable
fun SearchGlyphIcon(color: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        drawCircle(
            color = color,
            radius = w * 0.30f,
            center = Offset(w * 0.44f, w * 0.44f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(w * 0.67f, w * 0.67f),
            end = Offset(w * 0.86f, w * 0.86f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ScanFrameIcon(color: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.16f
        val arm = w * 0.20f
        // Four minimal viewfinder corners
        val corners = listOf(
            Path().apply { moveTo(pad, pad + arm); lineTo(pad, pad); lineTo(pad + arm, pad) },
            Path().apply { moveTo(w - pad - arm, pad); lineTo(w - pad, pad); lineTo(w - pad, pad + arm) },
            Path().apply { moveTo(pad, h - pad - arm); lineTo(pad, h - pad); lineTo(pad + arm, h - pad) },
            Path().apply { moveTo(w - pad - arm, h - pad); lineTo(w - pad, h - pad); lineTo(w - pad, h - pad - arm) },
        )
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        corners.forEach { drawPath(it, color = color, style = stroke) }
        drawLine(
            color = color,
            start = Offset(w * 0.26f, h * 0.50f),
            end = Offset(w * 0.74f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun BackArrowIcon(color: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.60f, h * 0.22f)
            lineTo(w * 0.30f, h * 0.50f)
            lineTo(w * 0.60f, h * 0.78f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SettingsIcon(color: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.11f
        // Clean monochrome 2-slider settings icon (Apple / Linear style)
        drawLine(color, Offset(w * 0.15f, h * 0.33f), Offset(w * 0.56f, h * 0.33f), sw, StrokeCap.Round)
        drawCircle(color, r, Offset(w * 0.68f, h * 0.33f), style = Stroke(width = sw))
        drawLine(color, Offset(w * 0.80f, h * 0.33f), Offset(w * 0.85f, h * 0.33f), sw, StrokeCap.Round)

        drawLine(color, Offset(w * 0.15f, h * 0.67f), Offset(w * 0.20f, h * 0.67f), sw, StrokeCap.Round)
        drawCircle(color, r, Offset(w * 0.32f, h * 0.67f), style = Stroke(width = sw))
        drawLine(color, Offset(w * 0.44f, h * 0.67f), Offset(w * 0.85f, h * 0.67f), sw, StrokeCap.Round)
    }
}

@Composable
fun PinStarIcon(color: Color, filled: Boolean, size: Dp = 19.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.61f, h * 0.38f)
            lineTo(w * 0.87f, h * 0.41f)
            lineTo(w * 0.68f, h * 0.59f)
            lineTo(w * 0.73f, h * 0.85f)
            lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.27f, h * 0.85f)
            lineTo(w * 0.32f, h * 0.59f)
            lineTo(w * 0.13f, h * 0.41f)
            lineTo(w * 0.39f, h * 0.38f)
            close()
        }
        if (filled) {
            drawPath(path, color = color)
        } else {
            drawPath(
                path,
                color = color,
                style = Stroke(width = 1.65.dp.toPx(), join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun CloseGlyphIcon(color: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val pad = this.size.width * 0.24f
        val end = this.size.width - pad
        drawLine(color, Offset(pad, pad), Offset(end, end), sw, StrokeCap.Round)
        drawLine(color, Offset(end, pad), Offset(pad, end), sw, StrokeCap.Round)
    }
}

@Composable
fun RefreshGlyphIcon(color: Color, size: Dp = 18.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.75.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val arrow = Path().apply {
            moveTo(w * 0.74f, h * 0.16f)
            lineTo(w * 0.82f, h * 0.34f)
            lineTo(w * 0.63f, h * 0.34f)
        }
        drawPath(arrow, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ChevronRightIcon(color: Color, size: Dp = 15.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.65.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.36f, h * 0.24f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.76f)
        }
        drawPath(p, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ShieldCheckIcon(color: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.65.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.84f, h * 0.25f)
            lineTo(w * 0.84f, h * 0.52f)
            cubicTo(w * 0.84f, h * 0.74f, w * 0.66f, h * 0.86f, w * 0.50f, h * 0.90f)
            cubicTo(w * 0.34f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.25f)
            close()
        }
        drawPath(shield, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        val check = Path().apply {
            moveTo(w * 0.36f, h * 0.52f)
            lineTo(w * 0.47f, h * 0.63f)
            lineTo(w * 0.66f, h * 0.41f)
        }
        drawPath(check, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun AlertTriangleIcon(color: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val sw = 1.65.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        val tri = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.84f)
            lineTo(w * 0.12f, h * 0.84f)
            close()
        }
        drawPath(tri, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawLine(color, Offset(w * 0.50f, h * 0.40f), Offset(w * 0.50f, h * 0.62f), sw, StrokeCap.Round)
        drawCircle(color, radius = sw * 0.55f, center = Offset(w * 0.50f, h * 0.73f))
    }
}
