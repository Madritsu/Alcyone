package com.rule34swift.android.ui

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

// ═══ Запасные палитры (Android < 12 или dynamicColor = false) ═══
private val LightColors = lightColorScheme(
    primary = Color(0xFF5B588D), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2DFFF), onPrimaryContainer = Color(0xFF1A1744),
    secondary = Color(0xFF5E5C71), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E0F9), onSecondaryContainer = Color(0xFF1A1A2C),
    tertiary = Color(0xFF7A5367), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EA), onTertiaryContainer = Color(0xFF2E1121),
    background = Color(0xFFFBF8FF), onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFBF8FF), onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFE4E1EC), onSurfaceVariant = Color(0xFF47464F),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFF0EDF4), surfaceContainerHigh = Color(0xFFEAE7EF),
    surfaceContainerHighest = Color(0xFFE4E1E9),
    outline = Color(0xFF787680), outlineVariant = Color(0xFFC8C5D0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC4C0FF), onPrimary = Color(0xFF2D2A5B),
    primaryContainer = Color(0xFF434073), onPrimaryContainer = Color(0xFFE2DFFF),
    secondary = Color(0xFFC7C4DD), onSecondary = Color(0xFF2F2F42),
    secondaryContainer = Color(0xFF454559), onSecondaryContainer = Color(0xFFE4E0F9),
    tertiary = Color(0xFFE9B9D2), onTertiary = Color(0xFF46263A),
    tertiaryContainer = Color(0xFF5F3C51), onTertiaryContainer = Color(0xFFFFD8EA),
    background = Color(0xFF131316), onBackground = Color(0xFFE4E1E6),
    surface = Color(0xFF131316), onSurface = Color(0xFFE4E1E6),
    surfaceVariant = Color(0xFF47464F), onSurfaceVariant = Color(0xFFC8C5D0),
    surfaceContainerLowest = Color(0xFF0E0E11), surfaceContainerLow = Color(0xFF1B1B1F),
    surfaceContainer = Color(0xFF1F1F23), surfaceContainerHigh = Color(0xFF2A2A2E),
    surfaceContainerHighest = Color(0xFF353539),
    outline = Color(0xFF918F9A), outlineVariant = Color(0xFF47464F)
)

// ═══ Типографика: системный шрифт, чуть более выразительные заголовки ═══
private val baseTypography = Typography()
val AppTypography = baseTypography.copy(
    headlineMedium = baseTypography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = baseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = baseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = baseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = baseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)

@Composable
fun Rule34SwiftTheme(themeMode: String = "dark", dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    val darkTheme = when (themeMode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val context = LocalContext.current
    val colors: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
}
