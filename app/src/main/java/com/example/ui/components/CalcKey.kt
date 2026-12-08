package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.prefs.DisplayStyle
import com.example.ui.theme.CalcTheme

enum class CalcKeyType {
    DIGIT,
    FUNCTION,
    OPERATOR,
    SCIENTIFIC
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalcKey(
    label: String,
    contentDesc: String,
    keyType: CalcKeyType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    isActive: Boolean = false,
    cornerRadiusOverride: Dp? = null,
    textStyleOverride: TextStyle? = null,
    iconOverride: ImageVector? = null,
    iconSize: Dp = 24.dp,
    contentColorOverride: Color? = null,
    testTag: String? = null
) {
    val colors = CalcTheme.colors
    val typography = CalcTheme.typography
    val displayStyle = CalcTheme.displayStyle
    val isNeumorphic = CalcTheme.isNeumorphic
    val reduceMotion = isReduceMotionEnabled()
    val haptic = LocalHapticFeedback.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressedScale = if (isNeumorphic) 0.98f else 0.93f
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (isPressed || reduceMotion) {
            tween(durationMillis = if (reduceMotion) 0 else 70)
        } else {
            spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
        },
        label = "key_scale"
    )

    val isOperator = keyType == CalcKeyType.OPERATOR
    val topColorTarget = when {
        isOperator && isPressed -> colors.accentPressed
        isOperator -> colors.accent
        isActive -> colors.segmentActive
        isPressed -> colors.keyNeutralPressed
        else -> colors.keyNeutral
    }
    val bottomColorTarget = when {
        isOperator && isPressed -> colors.accentPressed
        isOperator -> colors.accentGradientEnd
        isActive -> colors.segmentActive
        isPressed -> colors.keyNeutralPressed
        else -> colors.keyNeutralBottom
    }

    val topColor by animateColorAsState(
        targetValue = topColorTarget,
        animationSpec = tween(durationMillis = if (isPressed) 75 else 130),
        label = "key_top_bg"
    )
    val bottomColor by animateColorAsState(
        targetValue = bottomColorTarget,
        animationSpec = tween(durationMillis = if (isPressed) 75 else 130),
        label = "key_bot_bg"
    )

    val textColor = contentColorOverride ?: when {
        isNeumorphic && (isOperator || isActive) -> colors.accent
        isNeumorphic && keyType == CalcKeyType.FUNCTION -> colors.textSecondary
        isOperator -> Color.White
        isActive -> colors.segmentActiveText
        else -> colors.textPrimary
    }

    val textStyle = textStyleOverride ?: when (keyType) {
        CalcKeyType.DIGIT, CalcKeyType.OPERATOR -> typography.keyLabel
        CalcKeyType.FUNCTION -> typography.keyLabelSmall
        CalcKeyType.SCIENTIFIC -> typography.keyLabelFunction
    }

    val radius = when {
        displayStyle == DisplayStyle.CLASSIC -> 4.dp
        cornerRadiusOverride != null -> cornerRadiusOverride
        keyType == CalcKeyType.SCIENTIFIC -> 16.dp
        else -> 28.dp
    }
    val shape = RoundedCornerShape(radius)
    val borderBrush = if (isOperator) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.14f))
        )
    } else if (isActive) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.16f))
        )
    } else {
        Brush.verticalGradient(
            listOf(colors.keyBorder, colors.keyBorderBottom)
        )
    }
    val shadowColor = if (isOperator) {
        colors.accent.copy(alpha = 0.36f)
    } else {
        colors.softShadow
    }
    val topSheen = if (isOperator || isActive) Color.White.copy(alpha = 0.24f) else colors.glassSpecularSheen

    val surfaceModifier = if (isNeumorphic) {
        if (isPressed || isActive) {
            Modifier.neumorphicInset(
                shape = shape,
                surfaceColor = colors.surface,
                offset = 4.dp,
                blurRadius = 8.dp
            )
        } else {
            Modifier.neumorphicRaised(
                shape = shape,
                surfaceColor = colors.surface,
                offset = 5.dp,
                blurRadius = 10.dp
            )
        }
    } else {
        Modifier
            .shadow(
                elevation = if (isPressed) 1.dp else if (isOperator) 9.dp else 5.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topSheen, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.40f
                    ),
                    size = Size(size.width, size.height * 0.40f)
                )
            }
            .border(0.95.dp, borderBrush, shape)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceModifier)
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
                onLongClick = if (onLongClick != null) {
                    {
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onLongClick()
                    }
                } else null
            )
            .semantics { contentDescription = contentDesc }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (iconOverride != null) {
            Icon(
                imageVector = iconOverride,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Text(
                text = label,
                style = textStyle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
