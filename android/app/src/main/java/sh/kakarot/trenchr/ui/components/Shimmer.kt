package sh.kakarot.trenchr.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun rememberShimmerColor(): Color {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    return Color.White.copy(alpha = alpha)
}

@Composable
fun MarketListSkeleton(rowCount: Int = 8) {
    val fill = rememberShimmerColor()
    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(rowCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(fill),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill),
                    )
                    Box(
                        modifier = Modifier
                            .width(116.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(fill),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.width(88.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill),
                    )
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill),
                    )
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
fun ChartShimmerBox() {
    val fill = rememberShimmerColor()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fill),
    )
}
