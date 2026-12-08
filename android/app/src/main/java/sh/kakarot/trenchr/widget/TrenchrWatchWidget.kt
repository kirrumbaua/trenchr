package sh.kakarot.trenchr.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import sh.kakarot.trenchr.MainActivity
import sh.kakarot.trenchr.data.AlertStore
import sh.kakarot.trenchr.domain.Formatters
import sh.kakarot.trenchr.worker.NotificationHelper

class TrenchrWatchWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = AlertStore(context).loadWidgetSnapshot()
        provideContent {
            WidgetContent(
                context = context,
                mint = snap?.mint ?: "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
                symbol = snap?.symbol ?: "BONK",
                name = snap?.name ?: "Tap to watch a Solana token",
                priceText = if (snap != null && snap.priceUsd > 0.0) {
                    Formatters.formatPriceUsd(snap.priceUsd)
                } else {
                    "--"
                },
                changePct = snap?.priceChange24h,
            )
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        mint: String,
        symbol: String,
        name: String,
        priceText: String,
        changePct: Double?,
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationHelper.EXTRA_OPEN_MINT, mint)
        }
        val deltaColor = when {
            changePct == null -> Color(0xFFA1A1AA)
            changePct >= 0.0 -> Color(0xFF0ECB81)
            else -> Color(0xFFF6465D)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .cornerRadius(16.dp)
                .clickable(actionStartActivity(openIntent))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = symbol,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFFFFF)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = Formatters.formatSignedPercent(changePct),
                    style = TextStyle(
                        color = ColorProvider(deltaColor),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = priceText,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFFFFF)),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Trenchr · CoinGecko API",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF94949D)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            if (priceText == "--") {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = name,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF71717A)),
                        fontSize = 11.sp,
                    ),
                )
            }
        }
    }
}

class TrenchrWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrenchrWatchWidget()
}
