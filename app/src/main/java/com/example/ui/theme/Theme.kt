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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemeMode

private val YahidaLightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = GoldSoftLight,
    onPrimaryContainer = Gold800,
    secondary = Gold500,
    onSecondary = Navy900,
    secondaryContainer = GoldSoftLight,
    onSecondaryContainer = Gold800,
    tertiary = EmeraldLight,
    onTertiary = Color.White,
    background = SlateBgLight,
    onBackground = SlateInkLight,
    surface = Color.White,
    onSurface = SlateTextLight,
    surfaceVariant = SlateSurface2Light,
    onSurfaceVariant = SlateMutedLight,
    surfaceBright = Color.White,
    surfaceDim = SlateBgLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = SlateSurface2Light,
    surfaceContainerHigh = Color(0xFFEEF2F7),
    surfaceContainerHighest = Color(0xFFE5EBF4),
    outline = SlateLineLight,
    outlineVariant = SlateLineLight,
    error = CrimsonLight,
    onError = Color.White
)

private val YahidaDarkColorScheme = darkColorScheme(
    primary = Gold500,
    onPrimary = Navy950,
    primaryContainer = GoldSoftDark,
    onPrimaryContainer = Gold300,
    secondary = Gold400,
    onSecondary = Navy950,
    secondaryContainer = Navy800,
    onSecondaryContainer = Gold300,
    tertiary = EmeraldDark,
    onTertiary = Navy950,
    background = Navy950,
    onBackground = SlateInkDark,
    surface = Navy850,
    onSurface = SlateTextDark,
    surfaceVariant = Navy800,
    onSurfaceVariant = SlateMutedDark,
    surfaceBright = Navy750,
    surfaceDim = Navy950,
    surfaceContainerLowest = Navy950,
    surfaceContainerLow = Navy900,
    surfaceContainer = Navy850,
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Navy750,
    outline = SlateLineDark,
    outlineVariant = SlateLineDark,
    error = CrimsonDark,
    onError = Navy950
)

val YahidaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object YahidaTheme {
    val colors: YahidaColors
        @Composable
        get() = LocalYahidaColors.current
}

@Composable
fun YahidaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) YahidaDarkColorScheme else YahidaLightColorScheme
    val extendedColors = if (isDark) DarkYahidaColors else LightYahidaColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(isDark, view) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalYahidaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = YahidaTypography,
            shapes = YahidaShapes,
            content = content
        )
    }
}
