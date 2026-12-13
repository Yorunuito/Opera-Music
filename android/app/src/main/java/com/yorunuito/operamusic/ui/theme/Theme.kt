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

val DarkBlack = Color(0xFF000000)
val DarkSurface = Color(0xFF0A0A0A)
val DarkCard = Color(0xFF181818)
val DarkElevated = Color(0xFF222222)
val DarkBorder = Color(0xFF2A2A2A)
val DarkText = Color(0xFFF5F5F5)
val DarkTextSub = Color(0xFFBBBBBB)
val DarkTextDim = Color(0xFF888888)

val LightChrome = Color(0xFFE5E5E5)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFFAFAFA)
val LightElevated = Color(0xFFEEEEEE)
val LightBorder = Color(0xFFE2E2E2)
val LightText = Color(0xFF111111)
val LightTextSub = Color(0xFF444444)

private val OperaDarkScheme = darkColorScheme(
    primary = OperaGreen,
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF133A22),
    onPrimaryContainer = OperaGreenBright,
    secondary = OperaGreenBright,
    onSecondary = Color(0xFF0A0A0A),
    secondaryContainer = Color(0xFF262626),
    onSecondaryContainer = DarkText,
    tertiary = OperaGreenBright,
    onTertiary = Color(0xFF0A0A0A),
    tertiaryContainer = Color(0xFF1F2A22),
    onTertiaryContainer = DarkText,
    background = DarkBlack,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSub,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = DarkBlack,
    surfaceContainerLow = Color(0xFF111111),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkElevated,
    surfaceContainerHighest = Color(0xFF2C2C2C),
    inverseSurface = Color(0xFF222222),
    inverseOnSurface = DarkText,
    outline = DarkBorder,
    outlineVariant = Color(0xFF222222),
    error = Color(0xFFE05A5A),
    onError = Color.White,
)

private val OperaLightScheme = lightColorScheme(
    primary = OperaGreen,
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFFD7F5E1),
    onPrimaryContainer = Color(0xFF0A4D21),
    secondary = OperaGreenInkLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E4E4),
    onSecondaryContainer = LightText,
    tertiary = OperaGreenInkLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE6F4EA),
    onTertiaryContainer = LightText,
    background = LightChrome,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSub,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF4F4F4),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = Color(0xFFE3E3E3),
    inverseSurface = Color(0xFF222222),
    inverseOnSurface = Color.White,
    outline = LightBorder,
    outlineVariant = Color(0xFFDCDCDC),
    error = Color(0xFFD32F2F),
    onError = Color.White,
)

private val OperaTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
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
