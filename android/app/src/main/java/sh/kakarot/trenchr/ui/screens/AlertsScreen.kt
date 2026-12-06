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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.theme.GeistFamily
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun AlertsScreen(
    alerts: List<PriceAlert>,
    isChecking: Boolean,
    statusNotice: String?,
    onCheckNow: () -> Unit,
    onOpenToken: (String) -> Unit,
    onDeleteAlert: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TrenchrColors.Black)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Alerts",
                fontFamily = GeistFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = (-0.5).sp,
                color = TrenchrColors.White,
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCheckNow),
                contentAlignment = Alignment.Center,
            ) {
                if (isChecking) {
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

        if (!statusNotice.isNullOrBlank()) {
            Text(
                text = statusNotice,
                fontFamily = GeistFamily,
                fontSize = 12.sp,
                color = TrenchrColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = TrenchrColors.Hairline)

        if (alerts.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "No alerts yet",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open any token to set a take-profit, stop-loss, or liquidity drop trigger.",
                    fontFamily = GeistFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = TrenchrColors.TextMuted,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(alerts, key = { it.id }) { alert ->
                    AlertCard(
                        alert = alert,
                        onOpen = { onOpenToken(alert.mint) },
                        onDelete = { onDeleteAlert(alert.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCard(
    alert: PriceAlert,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val targetText = if (alert.type == AlertType.LIQUIDITY_DROP) {
        Formatters.formatCompactUsd(alert.targetValue)
    } else {
        Formatters.formatPriceUsd(alert.targetValue)
    }
    val triggered = alert.triggeredAt != null
    val statusColor = when {
        triggered && alert.type == AlertType.TAKE_PROFIT -> TrenchrColors.MarketGreen
        triggered -> TrenchrColors.MarketRed
        else -> TrenchrColors.TextSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokenLogo(
            imageUrl = alert.imageUrl,
            symbol = alert.symbol,
            size = 36.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = alert.symbol,
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = TrenchrColors.White,
                )
                Text(
                    text = if (triggered) "Triggered" else "Active",
                    fontFamily = GeistFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = statusColor,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${alert.type.shortLabel} $targetText",
                fontFamily = GeistFamily,
                fontSize = 13.sp,
                color = TrenchrColors.TextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            CloseGlyphIcon(color = TrenchrColors.TextMuted, size = 15.dp)
        }
    }
}
