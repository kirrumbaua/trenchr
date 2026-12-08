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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import sh.kakarot.trenchr.domain.AlertEvaluator
import sh.kakarot.trenchr.domain.AlertType
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.domain.PriceAlert
import sh.kakarot.trenchr.ui.components.CloseGlyphIcon
import sh.kakarot.trenchr.ui.components.RefreshGlyphIcon
import sh.kakarot.trenchr.ui.components.TokenLogo
import sh.kakarot.trenchr.ui.theme.TrenchrColors

@Composable
fun AlertsScreen(
    alerts: List<PriceAlert>,
    hasSgt: Boolean,
    isChecking: Boolean,
    statusNotice: String?,
    onCheckNow: () -> Unit,
    onOpenToken: (String) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onBrowseMarkets: () -> Unit,
) {
    val activeCount = alerts.count { it.enabled && it.triggeredAt == null }
    val slotLabel = if (hasSgt) {
        "Seeker SGT · Unlimited"
    } else {
        "$activeCount / ${AlertEvaluator.STANDARD_MAX_ALERTS} slots"
    }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Alerts",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TrenchrColors.White,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(TrenchrColors.Surface1)
                        .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = slotLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasSgt) TrenchrColors.MarketGreen else TrenchrColors.TextSecondary,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCheckNow)
                    .semantics {
                        contentDescription = "Check alerts against live prices now"
                        role = Role.Button
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = TrenchrColors.White,
                        strokeWidth = 1.75.dp,
                    )
                } else {
                    RefreshGlyphIcon(color = TrenchrColors.TextSecondary, size = 19.dp)
                }
            }
        }

        if (!statusNotice.isNullOrBlank()) {
            Text(
                text = statusNotice,
                style = MaterialTheme.typography.bodySmall,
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
                    text = "No Exit Guards armed yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = TrenchrColors.White,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Open any Solana token to arm a 1-tap take-profit, stop-loss, or pool rug alert that wakes up straight into Swap.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrenchrColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TrenchrColors.White)
                        .clickable(onClick = onBrowseMarkets)
                        .semantics {
                            contentDescription = "Browse live markets to arm Exit Guard"
                            role = Role.Button
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Browse live markets",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrenchrColors.Black,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Background checks powered by CoinGecko API",
                    style = MaterialTheme.typography.labelSmall,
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
                item(contentType = "footer") {
                    Text(
                        text = "Background price & liquidity alerts powered by CoinGecko API",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrenchrColors.TextMuted,
                        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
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
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(TrenchrColors.Surface1)
            .border(0.5.dp, TrenchrColors.Hairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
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
                    style = MaterialTheme.typography.titleMedium,
                    color = TrenchrColors.White,
                )
                Text(
                    text = if (triggered) "Triggered" else "Active",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = statusColor,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${alert.type.shortLabel} $targetText",
                style = MaterialTheme.typography.bodySmall,
                color = TrenchrColors.TextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete)
                .semantics {
                    contentDescription = "Delete ${alert.symbol} ${alert.type.label} alert"
                    role = Role.Button
                },
            contentAlignment = Alignment.Center,
        ) {
            CloseGlyphIcon(color = TrenchrColors.TextMuted, size = 16.dp)
        }
    }
}
