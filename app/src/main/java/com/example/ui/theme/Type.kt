package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Light),
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold)
)

@Immutable
data class CalcTypography(
    val displayMain: TextStyle,
    val displayMainSmall: TextStyle,
    val displayMainTiny: TextStyle,
    val expression: TextStyle,
    val keyLabel: TextStyle,
    val keyLabelFunction: TextStyle,
    val keyLabelSmall: TextStyle,
    val screenTitle: TextStyle,
    val sectionHeader: TextStyle,
    val rowTitle: TextStyle,
    val rowValue: TextStyle,
    val caption: TextStyle,
    val segmentLabel: TextStyle,
    val appName: TextStyle
)

fun buildCalcTypography(scale: Float = 1.0f): CalcTypography {
    return CalcTypography(
        displayMain = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = (72f * scale).sp,
            lineHeight = (80f * scale).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMainSmall = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = (56f * scale).sp,
            lineHeight = (64f * scale).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMainTiny = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = (40f * scale).sp,
            lineHeight = (48f * scale).sp,
            fontFeatureSettings = "tnum"
        ),
        expression = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (24f * scale).sp,
            lineHeight = (30f * scale).sp,
            fontFeatureSettings = "tnum"
        ),
        keyLabel = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (32f * scale).sp,
            lineHeight = (36f * scale).sp,
            fontFeatureSettings = "tnum"
        ),
        keyLabelFunction = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (18f * scale).sp,
            lineHeight = (22f * scale).sp
        ),
        keyLabelSmall = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (22f * scale).sp,
            lineHeight = (26f * scale).sp
        ),
        screenTitle = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp
        ),
        sectionHeader = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        rowTitle = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp
        ),
        rowValue = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            fontFeatureSettings = "tnum"
        ),
        caption = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        segmentLabel = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        appName = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp
        )
    )
}

val DefaultCalcTypography = buildCalcTypography(1.0f)

val MaterialTypography = Typography(
    displayLarge = DefaultCalcTypography.displayMain,
    displayMedium = DefaultCalcTypography.displayMainSmall,
    displaySmall = DefaultCalcTypography.displayMainTiny,
    headlineSmall = DefaultCalcTypography.appName,
    titleMedium = DefaultCalcTypography.screenTitle,
    bodyLarge = DefaultCalcTypography.rowTitle,
    bodyMedium = DefaultCalcTypography.rowValue,
    bodySmall = DefaultCalcTypography.caption,
    labelLarge = DefaultCalcTypography.segmentLabel,
    labelSmall = DefaultCalcTypography.sectionHeader
)

val LocalCalcTypography = staticCompositionLocalOf { DefaultCalcTypography }
