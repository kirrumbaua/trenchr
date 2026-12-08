package sh.kakarot.trenchr.ui.theme

import android.provider.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val Hairline = Color(0x1AFFFFFF) // rgba(255,255,255,0.10)
    val HairlineStrong = Color(0x2EFFFFFF) // rgba(255,255,255,0.18)
    val White = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB4B4BD) // >= 9:1 contrast on #000 / #111113
    val TextMuted = Color(0xFF8E8E98)     // >= 5.5:1 WCAG AA contrast on #111113

    // Strictly functional market & safety signals only (zero decorative accent soup)
    val MarketGreen = Color(0xFF0ECB81)
    val MarketGreenSoft = Color(0x210ECB81)
    val MarketAmber = Color(0xFFF5A524)
    val MarketAmberSoft = Color(0x24F5A524)
    val MarketRed = Color(0xFFF6465D)
    val MarketRedSoft = Color(0x24F6465D)
}

val LocalReducedMotion = compositionLocalOf { false }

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
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.44).sp,
        fontFeatureSettings = "tnum",
    ),
    titleLarge = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum",
    ),
    titleSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyLarge = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum",
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    bodySmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    labelMedium = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontFamily = GeistFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum",
    ),
)

private val MonochromeScheme = darkColorScheme(
    primary = TrenchrColors.White,
    onPrimary = TrenchrColors.Black,
    primaryContainer = TrenchrColors.Surface2,
    onPrimaryContainer = TrenchrColors.White,
    secondary = TrenchrColors.SecondaryButton,
    onSecondary = TrenchrColors.White,
    secondaryContainer = TrenchrColors.Surface2,
    onSecondaryContainer = TrenchrColors.White,
    background = TrenchrColors.Black,
    onBackground = TrenchrColors.TextPrimary,
    surface = TrenchrColors.Surface1,
    onSurface = TrenchrColors.TextPrimary,
    surfaceVariant = TrenchrColors.Surface2,
    onSurfaceVariant = TrenchrColors.TextSecondary,
    surfaceContainerLowest = TrenchrColors.Black,
    surfaceContainerLow = TrenchrColors.Surface1,
    surfaceContainer = TrenchrColors.Surface1,
    surfaceContainerHigh = TrenchrColors.Surface2,
    surfaceContainerHighest = TrenchrColors.SecondaryButton,
    outline = TrenchrColors.Hairline,
    outlineVariant = TrenchrColors.HairlineStrong,
    error = TrenchrColors.MarketRed,
    onError = TrenchrColors.White,
    errorContainer = TrenchrColors.MarketRedSoft,
    onErrorContainer = TrenchrColors.MarketRed,
)

@Composable
fun TrenchrTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    MaterialTheme(
        colorScheme = MonochromeScheme,
        typography = TrenchrTypography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides TrenchrColors.TextPrimary,
            LocalTextStyle provides TrenchrTypography.bodyMedium,
            LocalReducedMotion provides reducedMotion,
            content = content,
        )
    }
}
