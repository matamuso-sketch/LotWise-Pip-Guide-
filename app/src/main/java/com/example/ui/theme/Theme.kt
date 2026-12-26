package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

@Immutable
data class LotWiseExtendedColors(
    val buy: Color,
    val buyContainer: Color,
    val sell: Color,
    val sellContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val border: Color,
    val borderStrong: Color,
    val cardElevated: Color,
    val textTertiary: Color,
    val isDark: Boolean,
)

private val DarkExtendedColors = LotWiseExtendedColors(
    buy = SignalEmerald,
    buyContainer = SignalEmeraldContainerDark,
    sell = SignalCoral,
    sellContainer = SignalCoralContainerDark,
    caution = SignalAmber,
    cautionContainer = SignalAmberContainerDark,
    info = SignalSky,
    infoContainer = SignalSkyContainerDark,
    border = ObsidianBorder,
    borderStrong = ObsidianBorderStrong,
    cardElevated = ObsidianCardHigh,
    textTertiary = InkLightTertiary,
    isDark = true,
)

private val LightExtendedColors = LotWiseExtendedColors(
    buy = SignalEmeraldDark,
    buyContainer = SignalEmeraldContainerLight,
    sell = SignalCoralDark,
    sellContainer = SignalCoralContainerLight,
    caution = SignalAmberDark,
    cautionContainer = SignalAmberContainerLight,
    info = SignalSkyDark,
    infoContainer = SignalSkyContainerLight,
    border = AlabasterBorder,
    borderStrong = AlabasterBorderStrong,
    cardElevated = AlabasterCardHigh,
    textTertiary = InkDarkTertiary,
    isDark = false,
)

val LocalLotWiseColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = ObsidianBase,
    primaryContainer = SignalEmeraldContainerDark,
    onPrimaryContainer = SignalEmerald,
    secondary = SignalAmber,
    onSecondary = ObsidianBase,
    secondaryContainer = SignalAmberContainerDark,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalSky,
    onTertiary = ObsidianBase,
    tertiaryContainer = SignalSkyContainerDark,
    onTertiaryContainer = SignalSky,
    error = SignalCoral,
    onError = Color.White,
    errorContainer = SignalCoralContainerDark,
    onErrorContainer = SignalCoral,
    background = ObsidianBase,
    onBackground = InkLightPrimary,
    surface = ObsidianSurface,
    onSurface = InkLightPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkLightSecondary,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = Color(0xFF233240),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1D2A36),
)

private val LightColorScheme = lightColorScheme(
    primary = SignalEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = SignalEmeraldContainerLight,
    onPrimaryContainer = SignalEmeraldDark,
    secondary = SignalAmberDark,
    onSecondary = Color.White,
    secondaryContainer = SignalAmberContainerLight,
    onSecondaryContainer = SignalAmberDark,
    tertiary = SignalSkyDark,
    onTertiary = Color.White,
    tertiaryContainer = SignalSkyContainerLight,
    onTertiaryContainer = SignalSkyDark,
    error = SignalCoralDark,
    onError = Color.White,
    errorContainer = SignalCoralContainerLight,
    onErrorContainer = SignalCoralDark,
    background = AlabasterBase,
    onBackground = InkDarkPrimary,
    surface = AlabasterSurface,
    onSurface = InkDarkPrimary,
    surfaceVariant = AlabasterCard,
    onSurfaceVariant = InkDarkSecondary,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterCardHigh,
    surfaceContainerHighest = Color(0xFFDFE8F0),
    outline = AlabasterBorder,
    outlineVariant = Color(0xFFE6EDF3),
)

val LotWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object LotWiseThemeTokens {
    val colors: LotWiseExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLotWiseColors.current
}

@Composable
fun LotWiseTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalLotWiseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LotWiseShapes,
            content = content,
        )
    }
}
