package com.example.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.DisplayStyle
import com.example.data.prefs.FontSizeOption

val LocalDisplayStyle = staticCompositionLocalOf { DisplayStyle.MODERN }
val LocalPopupSurface = staticCompositionLocalOf { false }
val LocalThemeMode = staticCompositionLocalOf { AppThemeMode.LIGHT }

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return object : Modifier.Node() {}
    }

    override fun hashCode(): Int = -1

    override fun equals(other: Any?): Boolean = other === this
}

object CalcTheme {
    val colors: CalcColors
        @Composable get() = LocalCalcColors.current
    val typography: CalcTypography
        @Composable get() = LocalCalcTypography.current
    val displayStyle: DisplayStyle
        @Composable get() = LocalDisplayStyle.current
    val isPopupSurface: Boolean
        @Composable get() = LocalPopupSurface.current
    val themeMode: AppThemeMode
        @Composable get() = LocalThemeMode.current
    val isNeumorphic: Boolean
        @Composable get() = LocalThemeMode.current == AppThemeMode.SOFT_NEUMORPHIC && !LocalPopupSurface.current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PopupSurfaceTheme(
    content: @Composable (CalcColors) -> Unit
) {
    val popupColors = CalcTheme.colors.asPopup()
    val popupScheme = if (popupColors.isDark) {
        darkColorScheme(
            primary = popupColors.accent,
            onPrimary = popupColors.segmentActiveText,
            background = popupColors.background,
            onBackground = popupColors.textPrimary,
            surface = popupColors.surface,
            onSurface = popupColors.textPrimary,
            surfaceVariant = popupColors.pillGlassTop,
            onSurfaceVariant = popupColors.textSecondary,
            surfaceContainerLowest = popupColors.background,
            surfaceContainerLow = popupColors.surface,
            surfaceContainer = popupColors.surface,
            surfaceContainerHigh = popupColors.surfaceGlassTop,
            surfaceContainerHighest = popupColors.pillGlassTop,
            outline = popupColors.glassHighlight,
            outlineVariant = popupColors.divider,
            error = popupColors.errorText
        )
    } else {
        lightColorScheme(
            primary = popupColors.accent,
            onPrimary = popupColors.surface,
            background = popupColors.background,
            onBackground = popupColors.textPrimary,
            surface = popupColors.surface,
            onSurface = popupColors.textPrimary,
            surfaceVariant = popupColors.pillGlassTop,
            onSurfaceVariant = popupColors.textSecondary,
            surfaceContainerLowest = popupColors.surface,
            surfaceContainerLow = popupColors.surface,
            surfaceContainer = popupColors.surface,
            surfaceContainerHigh = popupColors.surfaceGlassTop,
            surfaceContainerHighest = popupColors.pillGlassTop,
            outline = popupColors.glassHighlight,
            outlineVariant = popupColors.divider,
            error = popupColors.errorText
        )
    }

    CompositionLocalProvider(
        LocalCalcColors provides popupColors,
        LocalPopupSurface provides true
    ) {
        MaterialTheme(
            colorScheme = popupScheme,
            typography = MaterialTypography
        ) {
            CompositionLocalProvider(
                LocalIndication provides NoIndication,
                LocalRippleConfiguration provides null
            ) {
                content(popupColors)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkModeOverride: Boolean? = null,
    displayStyle: DisplayStyle = DisplayStyle.MODERN,
    fontSizeOption: FontSizeOption = FontSizeOption.LARGE,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val calcColors = when (themeMode) {
        AppThemeMode.LIGHT -> LightCalcColors
        AppThemeMode.DARK -> DarkCalcColors
        AppThemeMode.OPTICAL_RAIN_GLASS -> OpticalRainGlassCalcColors
        AppThemeMode.SOFT_NEUMORPHIC -> SoftNeumorphicCalcColors
        AppThemeMode.SOFT_OFF_WHITE -> SoftOffWhiteCalcColors
        AppThemeMode.CREAMY_OAT_MILK -> CreamyOatMilkCalcColors
        AppThemeMode.WARM_SEPIA -> WarmSepiaCalcColors
        AppThemeMode.SYSTEM -> if (darkModeOverride ?: systemDark) DarkCalcColors else LightCalcColors
    }
    val useDark = calcColors.isDark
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
        LocalDisplayStyle provides displayStyle,
        LocalThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = MaterialTypography
        ) {
            CompositionLocalProvider(
                LocalIndication provides NoIndication,
                LocalRippleConfiguration provides null,
                content = content
            )
        }
    }
}
