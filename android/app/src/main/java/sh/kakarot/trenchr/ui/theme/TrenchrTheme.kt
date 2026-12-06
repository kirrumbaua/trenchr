package sh.kakarot.trenchr.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import sh.kakarot.trenchr.R

object TrenchrColors {
    val Black = Color(0xFF000000)
    val Surface1 = Color(0xFF111113)
    val Surface2 = Color(0xFF18181B)
    val SecondaryButton = Color(0xFF1C1C1F)
    val Hairline = Color(0x14FFFFFF) // rgba(255,255,255,0.08)
    val HairlineStrong = Color(0x26FFFFFF) // rgba(255,255,255,0.15)
    val White = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA1A1AA)
    val TextMuted = Color(0xFF71717A)

    // Functional market colors: ONLY for live price deltas, candles, buy/sell flow, and PnL
    val MarketGreen = Color(0xFF0ECB81)
    val MarketGreenSoft = Color(0x1F0ECB81)
    val MarketRed = Color(0xFFF6465D)
    val MarketRedSoft = Color(0x1FF6465D)
}

val GeistFamily = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

val TrenchrTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.96).sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextPrimary,
    ),
    headlineSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.44).sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextPrimary,
    ),
    titleSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextPrimary,
    ),
    bodySmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextSecondary,
    ),
    labelMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextSecondary,
    ),
    labelSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
        color = TrenchrColors.TextMuted,
    ),
)

private val MonochromeScheme = darkColorScheme(
    primary = TrenchrColors.White,
    onPrimary = TrenchrColors.Black,
    secondary = TrenchrColors.SecondaryButton,
    onSecondary = TrenchrColors.White,
    background = TrenchrColors.Black,
    onBackground = TrenchrColors.TextPrimary,
    surface = TrenchrColors.Surface1,
    onSurface = TrenchrColors.TextPrimary,
    surfaceVariant = TrenchrColors.Surface2,
    onSurfaceVariant = TrenchrColors.TextSecondary,
    outline = TrenchrColors.Hairline,
    outlineVariant = TrenchrColors.Hairline,
)

@Composable
fun TrenchrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeScheme,
        typography = TrenchrTypography,
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides TrenchrTypography.bodyMedium,
            content = content,
        )
    }
}
