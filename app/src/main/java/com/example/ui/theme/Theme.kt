package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.DisplayStyle
import com.example.data.prefs.FontSizeOption

val LocalDisplayStyle = staticCompositionLocalOf { DisplayStyle.MODERN }

object CalcTheme {
    val colors: CalcColors
        @Composable get() = LocalCalcColors.current
    val typography: CalcTypography
        @Composable get() = LocalCalcTypography.current
    val displayStyle: DisplayStyle
        @Composable get() = LocalDisplayStyle.current
}

@Composable
fun CalculatorTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkModeOverride: Boolean? = null,
    displayStyle: DisplayStyle = DisplayStyle.MODERN,
    fontSizeOption: FontSizeOption = FontSizeOption.LARGE,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> darkModeOverride ?: systemDark
    }

    val calcColors = if (useDark) DarkCalcColors else LightCalcColors
    val calcTypography = remember(fontSizeOption) {
        buildCalcTypography(fontSizeOption.scale)
    }

    val materialColorScheme = if (useDark) {
        darkColorScheme(
            primary = calcColors.accent,
            onPrimary = calcColors.segmentActiveText,
            background = calcColors.background,
            onBackground = calcColors.textPrimary,
            surface = calcColors.surfaceTranslucent,
            onSurface = calcColors.textPrimary,
            surfaceVariant = calcColors.keyNeutral,
            onSurfaceVariant = calcColors.textSecondary,
            outline = calcColors.keyBorder,
            outlineVariant = calcColors.divider,
            error = calcColors.errorText
        )
    } else {
        lightColorScheme(
            primary = calcColors.accent,
            onPrimary = calcColors.surface,
            background = calcColors.background,
            onBackground = calcColors.textPrimary,
            surface = calcColors.surfaceTranslucent,
            onSurface = calcColors.textPrimary,
            surfaceVariant = calcColors.keyNeutral,
            onSurfaceVariant = calcColors.textSecondary,
            outline = calcColors.keyBorder,
            outlineVariant = calcColors.divider,
            error = calcColors.errorText
        )
    }

    CompositionLocalProvider(
        LocalCalcColors provides calcColors,
        LocalCalcTypography provides calcTypography,
        LocalDisplayStyle provides displayStyle
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = MaterialTypography,
            content = content
        )
    }
}
