package com.yorunuito.operamusic.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.yorunuito.operamusic.data.ThemeMode

val OperaGreen = Color(0xFF1DB954)
val OperaGreenBright = Color(0xFF1ED760)
val OperaGreenInkLight = Color(0xFF0F7A33)

val DarkBlack = Color(0xFF050505)
val DarkSurface = Color(0xFF080808)
val DarkCard = Color(0xFF141414)
val DarkElevated = Color(0xFF1E1E1E)
val DarkBorder = Color(0xFF282828)
val DarkText = Color(0xFFF6F6F6)
val DarkTextSub = Color(0xFFB5B5B5)
val DarkTextDim = Color(0xFF828282)

val LightChrome = Color(0xFFECEEF1)
val LightSurface = Color(0xFFF5F6F8)
val LightCard = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFEDEFF2)
val LightBorder = Color(0xFFDDE1E6)
val LightText = Color(0xFF101214)
val LightTextSub = Color(0xFF4D545C)

private val OperaDarkScheme = darkColorScheme(
    primary = OperaGreen,
    onPrimary = Color(0xFF080808),
    primaryContainer = Color(0xFF123820),
    onPrimaryContainer = OperaGreenBright,
    secondary = OperaGreenBright,
    onSecondary = Color(0xFF080808),
    secondaryContainer = Color(0xFF242424),
    onSecondaryContainer = DarkText,
    tertiary = OperaGreenBright,
    onTertiary = Color(0xFF080808),
    tertiaryContainer = Color(0xFF1A2A20),
    onTertiaryContainer = DarkText,
    background = DarkBlack,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSub,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = DarkBlack,
    surfaceContainerLow = Color(0xFF101010),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkElevated,
    surfaceContainerHighest = Color(0xFF292929),
    inverseSurface = Color(0xFF222222),
    inverseOnSurface = DarkText,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1F1F1F),
    error = Color(0xFFE56060),
    onError = Color.White,
)

private val OperaLightScheme = lightColorScheme(
    primary = OperaGreen,
    onPrimary = Color(0xFF080808),
    primaryContainer = Color(0xFFD5F5E0),
    onPrimaryContainer = Color(0xFF0A4D21),
    secondary = OperaGreenInkLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E7EB),
    onSecondaryContainer = LightText,
    tertiary = OperaGreenInkLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE5F4EB),
    onTertiaryContainer = LightText,
    background = LightChrome,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSub,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = Color(0xFFE2E5E9),
    inverseSurface = Color(0xFF222222),
    inverseOnSurface = Color.White,
    outline = LightBorder,
    outlineVariant = Color(0xFFE8EBEF),
    error = Color(0xFFD32F2F),
    onError = Color.White,
)

private val OperaTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun OperaMusicTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val scheme = if (dark) OperaDarkScheme else OperaLightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            try {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    window.decorView.setBackgroundColor(scheme.surface.toArgb())
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                }
            } catch (_: Throwable) {
            }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = OperaTypography,
        content = content,
    )
}
