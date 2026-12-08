package sh.kakarot.trenchr.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import sh.kakarot.trenchr.ui.theme.LocalReducedMotion
import sh.kakarot.trenchr.ui.theme.TrenchrColors

private val ShimmerBase = Color(0xFF1A1A1F)
private val ShimmerPeak = Color(0xFF2B2B33)

@Composable
fun rememberShimmerBrush(): Brush {
    if (LocalReducedMotion.current) {
        return SolidColor(Color(0xFF202026))
    }
    val transition = rememberInfiniteTransition(label = "shimmer_sweep")
    val translateX by transition.animateFloat(
        initialValue = -350f,
        targetValue = 1150f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )
    return Brush.linearGradient(
        colors = listOf(ShimmerBase, ShimmerPeak, ShimmerBase),
        start = Offset(translateX - 240f, 0f),
        end = Offset(translateX + 240f, 120f),
    )
}

@Composable
fun SkeletonBar(
    width: Dp,
    height: Dp,
    brush: Brush,
    radius: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(brush),
    )
}

@Composable
fun SkeletonFillBar(
    height: Dp,
    brush: Brush,
    radius: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(brush),
    )
}

@Composable
fun SkeletonCircle(
    size: Dp,
    brush: Brush,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush),
    )
}

@Composable
fun MarketListSkeleton(rowCount: Int = 8) {
    val brush = rememberShimmerBrush()
    val symWidths = listOf(56.dp, 68.dp, 76.dp)
    val subWidths = listOf(104.dp, 118.dp, 110.dp)
    val priceWidths = listOf(64.dp, 72.dp, 68.dp)
    val deltaWidths = listOf(44.dp, 50.dp, 46.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(rowCount) { idx ->
            val v = idx % 3
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 68.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonCircle(size = 38.dp, brush = brush)
                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBar(width = symWidths[v], height = 14.dp, brush = brush)
                        Spacer(modifier = Modifier.width(6.dp))
                        SkeletonBar(width = 42.dp, height = 10.dp, brush = brush)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    SkeletonBar(width = subWidths[v], height = 10.dp, brush = brush)
                    Spacer(modifier = Modifier.height(6.dp))
                    SkeletonBar(width = 82.dp, height = 3.dp, brush = brush, radius = 99.dp)
                }

                SkeletonBar(width = 56.dp, height = 20.dp, brush = brush, radius = 6.dp)
                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.defaultMinSize(minWidth = 96.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    SkeletonBar(width = priceWidths[v], height = 14.dp, brush = brush)
                    Spacer(modifier = Modifier.height(4.dp))
                    SkeletonBar(width = deltaWidths[v], height = 11.dp, brush = brush)
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = TrenchrColors.Hairline,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
fun ChartShimmerBox(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush),
    )
}

@Composable
fun WalletHoldingsSkeleton(
    rowCount: Int = 5,
    showSellButton: Boolean = false,
) {
    val brush = rememberShimmerBrush()
    val symWidths = listOf(54.dp, 66.dp, 60.dp)
    val subWidths = listOf(112.dp, 130.dp, 120.dp)
    val valWidths = listOf(64.dp, 74.dp, 68.dp)
    val pctWidths = listOf(42.dp, 48.dp, 44.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(rowCount) { idx ->
            val v = idx % 3
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonCircle(size = 36.dp, brush = brush)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    SkeletonBar(width = symWidths[v], height = 14.dp, brush = brush)
                    Spacer(modifier = Modifier.height(5.dp))
                    SkeletonBar(width = subWidths[v], height = 10.dp, brush = brush)
                }
                Column(horizontalAlignment = Alignment.End) {
                    SkeletonBar(width = valWidths[v], height = 14.dp, brush = brush)
                    Spacer(modifier = Modifier.height(5.dp))
                    SkeletonBar(width = pctWidths[v], height = 11.dp, brush = brush)
                }
                if (showSellButton) {
                    Spacer(modifier = Modifier.width(10.dp))
                    SkeletonBar(width = 52.dp, height = 38.dp, brush = brush, radius = 8.dp)
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = TrenchrColors.Hairline,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
fun WalletXRaySkeleton() {
    val brush = rememberShimmerBrush()
    Column(modifier = Modifier.fillMaxWidth()) {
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
                SkeletonBar(width = 76.dp, height = 10.dp, brush = brush)
                Spacer(modifier = Modifier.height(6.dp))
                SkeletonBar(width = 88.dp, height = 20.dp, brush = brush, radius = 5.dp)
            }
            Column(horizontalAlignment = Alignment.End) {
                SkeletonBar(width = 68.dp, height = 10.dp, brush = brush)
                Spacer(modifier = Modifier.height(6.dp))
                SkeletonBar(width = 76.dp, height = 20.dp, brush = brush, radius = 5.dp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        SkeletonBar(width = 140.dp, height = 12.dp, brush = brush)
        Spacer(modifier = Modifier.height(10.dp))
        WalletHoldingsSkeleton(rowCount = 4, showSellButton = false)
    }
}
