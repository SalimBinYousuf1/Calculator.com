package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.CalcColors
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.DarkCalcColors
import com.example.ui.theme.LightCalcColors
import com.example.ui.theme.OpticalRainGlassCalcColors
import com.example.ui.theme.PopupSurfaceTheme
import com.example.ui.theme.SoftNeumorphicCalcColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private enum class AutoSwipeStep {
    UP_THEME,
    DOWN_HISTORY,
    LEFT_SCIENTIFIC,
    RIGHT_BASIC
}

@Composable
fun GestureGuideDialog(
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val reduceMotion = isReduceMotionEnabled()
    var activeStep by remember { mutableIntStateOf(0) }
    var cycleStartStep by remember { mutableIntStateOf(0) }
    var cycleSeed by remember { mutableIntStateOf(0) }
    val stepProgress = remember { Animatable(0f) }

    LaunchedEffect(reduceMotion, cycleSeed) {
        if (reduceMotion) {
            activeStep = cycleStartStep
            stepProgress.snapTo(1f)
            return@LaunchedEffect
        }
        var current = cycleStartStep
        while (true) {
            for (offset in 0 until 4) {
                val stepIdx = (current + offset) % 4
                activeStep = stepIdx
                stepProgress.snapTo(0f)
                delay(240)
                stepProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
                )
                delay(850)
            }
            current = 0
            delay(500)
        }
    }

    PopupSurfaceTheme { popupColors ->
        Surface(
            color = popupColors.background,
            contentColor = popupColors.textPrimary,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(20f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("gesture_guide_dialog")
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val isLandscapeCompact = maxWidth >= 520.dp && maxHeight < 520.dp
                val isShortPortrait = !isLandscapeCompact && maxHeight < 600.dp
                val currentStep = AutoSwipeStep.entries[activeStep]

                if (isLandscapeCompact) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            DemoStageContainer(
                                step = currentStep,
                                progress = stepProgress.value,
                                popupColors = popupColors
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SwipeExplanationCard(
                                    step = currentStep,
                                    popupColors = popupColors,
                                    compact = true
                                )
                                StepIndicatorDots(
                                    activeStep = activeStep,
                                    popupColors = popupColors,
                                    onSelectStep = { idx ->
                                        cycleStartStep = idx
                                        cycleSeed++
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            EnterGuideButton(
                                popupColors = popupColors,
                                onDismiss = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 360.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 480.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            DemoStageContainer(
                                step = currentStep,
                                progress = stepProgress.value,
                                popupColors = popupColors
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isShortPortrait) 10.dp else 14.dp))

                        SwipeExplanationCard(
                            step = currentStep,
                            popupColors = popupColors,
                            compact = isShortPortrait
                        )

                        Spacer(modifier = Modifier.height(if (isShortPortrait) 8.dp else 12.dp))

                        StepIndicatorDots(
                            activeStep = activeStep,
                            popupColors = popupColors,
                            onSelectStep = { idx ->
                                cycleStartStep = idx
                                cycleSeed++
                            }
                        )

                        Spacer(modifier = Modifier.height(if (isShortPortrait) 10.dp else 14.dp))

                        EnterGuideButton(
                            popupColors = popupColors,
                            onDismiss = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 360.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoStageContainer(
    step: AutoSwipeStep,
    progress: Float,
    popupColors: CalcColors
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (maxHeight < 100.dp || maxWidth < 90.dp) return@BoxWithConstraints

        val aspect = 0.56f
        val stageHeight = minOf(maxHeight, maxWidth / aspect).coerceAtMost(460.dp)
        val stageWidth = (stageHeight * aspect).coerceAtMost(maxWidth)
        val cornerRadius = if (stageHeight < 240.dp) 22.dp else 32.dp

        Box(
            modifier = Modifier
                .width(stageWidth)
                .height(stageHeight)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = popupColors.softShadow,
                    spotColor = popupColors.softShadow
                )
                .clip(RoundedCornerShape(cornerRadius))
                .border(1.5.dp, popupColors.glassHighlight, RoundedCornerShape(cornerRadius))
                .clipToBounds()
                .testTag("gesture_demo_stage")
        ) {
            VisualCalculatorShowcase(
                step = step,
                progress = progress
            )
        }
    }
}

@Composable
private fun SwipeExplanationCard(
    step: AutoSwipeStep,
    popupColors: CalcColors,
    compact: Boolean
) {
    val badgeText: String
    val titleText: String
    val descText: String
    val directionIcon: ImageVector

    when (step) {
        AutoSwipeStep.UP_THEME -> {
            badgeText = stringResource(R.string.gesture_intro_up_badge)
            titleText = stringResource(R.string.gesture_intro_up_title)
            descText = stringResource(R.string.gesture_intro_up_desc)
            directionIcon = Icons.Rounded.ArrowUpward
        }
        AutoSwipeStep.DOWN_HISTORY -> {
            badgeText = stringResource(R.string.gesture_intro_down_badge)
            titleText = stringResource(R.string.gesture_intro_down_title)
            descText = stringResource(R.string.gesture_intro_down_desc)
            directionIcon = Icons.Rounded.ArrowDownward
        }
        AutoSwipeStep.LEFT_SCIENTIFIC -> {
            badgeText = stringResource(R.string.gesture_intro_left_badge)
            titleText = stringResource(R.string.gesture_intro_left_title)
            descText = stringResource(R.string.gesture_intro_left_desc)
            directionIcon = Icons.AutoMirrored.Rounded.ArrowBack
        }
        AutoSwipeStep.RIGHT_BASIC -> {
            badgeText = stringResource(R.string.gesture_intro_right_badge)
            titleText = stringResource(R.string.gesture_intro_right_title)
            descText = stringResource(R.string.gesture_intro_right_desc)
            directionIcon = Icons.AutoMirrored.Rounded.ArrowForward
        }
    }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
        },
        label = "swipe_explanation"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(popupColors.surfaceGlassTop)
                .border(1.dp, popupColors.glassHighlight, RoundedCornerShape(22.dp))
                .padding(
                    horizontal = 16.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(popupColors.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("gesture_step_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = null,
                    tint = popupColors.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = badgeText,
                    style = CalcTheme.typography.segmentLabel.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = popupColors.accent,
                    maxLines = 1
                )
            }

            Text(
                text = titleText,
                style = CalcTheme.typography.segmentLabel.copy(
                    fontSize = if (compact) 16.sp else 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = popupColors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("gesture_step_title")
            )

            Text(
                text = descText,
                style = CalcTheme.typography.segmentLabel.copy(
                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                    lineHeight = if (compact) 17.sp else 19.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = popupColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("gesture_step_desc")
            )
        }
    }
}

@Composable
private fun StepIndicatorDots(
    activeStep: Int,
    popupColors: CalcColors,
    onSelectStep: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(4) { idx ->
            val isCurrent = idx == activeStep
            val dotWidth by animateDpAsState(
                targetValue = if (isCurrent) 22.dp else 8.dp,
                animationSpec = tween(220),
                label = "dot_w_$idx"
            )
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Tab) { onSelectStep(idx) }
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) popupColors.accent
                            else popupColors.textSecondary.copy(alpha = 0.28f)
                        )
                        .testTag("gesture_step_dot_$idx")
                )
            }
        }
    }
}

@Composable
private fun EnterGuideButton(
    popupColors: CalcColors,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = popupColors.accent.copy(alpha = 0.35f),
                spotColor = popupColors.accent.copy(alpha = 0.35f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(popupColors.accent, popupColors.accentGradientEnd)
                )
            )
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(horizontal = 24.dp, vertical = 13.dp)
            .testTag("gesture_guide_dismiss"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.gesture_guide_enter),
            style = CalcTheme.typography.segmentLabel.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun VisualCalculatorShowcase(
    step: AutoSwipeStep,
    progress: Float
) {
    val themePalette: CalcColors = when (step) {
        AutoSwipeStep.UP_THEME -> {
            val scaled = (progress * 3f).coerceIn(0f, 3f)
            val palettes = listOf(
                LightCalcColors,
                DarkCalcColors,
                OpticalRainGlassCalcColors,
                SoftNeumorphicCalcColors
            )
            val idx = scaled.toInt().coerceIn(0, 2)
            val frac = scaled - idx
            lerpPalette(palettes[idx], palettes[idx + 1], frac)
        }
        else -> LightCalcColors
    }

    val rainIntensity = if (step == AutoSwipeStep.UP_THEME) {
        when {
            progress < 0.35f -> 0f
            progress < 0.72f -> ((progress - 0.35f) / 0.25f).coerceIn(0f, 1f)
            else -> (1f - ((progress - 0.72f) / 0.28f)).coerceIn(0f, 1f)
        }
    } else 0f

    val historySlide = when (step) {
        AutoSwipeStep.DOWN_HISTORY -> progress.coerceIn(0f, 1f)
        else -> 0f
    }

    val scientificSlide = when (step) {
        AutoSwipeStep.LEFT_SCIENTIFIC -> progress.coerceIn(0f, 1f)
        AutoSwipeStep.RIGHT_BASIC -> (1f - progress).coerceIn(0f, 1f)
        else -> 0f
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(themePalette.background, themePalette.backgroundBottom)
                )
            )
            .clipToBounds()
    ) {
        val compactStage = maxHeight < 290.dp
        val stagePad = if (compactStage) 8.dp else 14.dp
        val keyGap = if (compactStage) 4.dp else 7.dp
        val sciKeyGap = if (compactStage) 3.dp else 6.dp

        if (rainIntensity > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dropPositions = listOf(0.18f, 0.36f, 0.54f, 0.72f, 0.85f)
                dropPositions.forEachIndexed { i, nx ->
                    val ny = ((progress * 2.1f + i * 0.23f) % 1f)
                    val x = size.width * nx
                    val y = size.height * ny
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xAA9ED0FF).copy(alpha = 0.65f * rainIntensity)),
                            startY = y - 22.dp.toPx(),
                            endY = y
                        ),
                        start = Offset(x, y - 22.dp.toPx()),
                        end = Offset(x, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFFDCEEFF).copy(alpha = 0.75f * rainIntensity),
                        radius = 2.4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = stagePad, vertical = stagePad),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactStage) 20.dp else 28.dp)
                    .graphicsLayer { alpha = scientificSlide.coerceIn(0f, 1f) }
                    .clip(CircleShape)
                    .background(themePalette.segmentTrack)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (scientificSlide < 0.5f) themePalette.segmentActive else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        tint = if (scientificSlide < 0.5f) themePalette.segmentActiveText else themePalette.textSecondary,
                        modifier = Modifier.size(if (compactStage) 11.dp else 14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (scientificSlide >= 0.5f) themePalette.segmentActive else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = null,
                        tint = if (scientificSlide >= 0.5f) themePalette.segmentActiveText else themePalette.textSecondary,
                        modifier = Modifier.size(if (compactStage) 11.dp else 14.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (scientificSlide >= 0.5f) "sin(90)" else "125 × 8",
                    fontSize = if (compactStage) 10.sp else 14.sp,
                    color = themePalette.textSecondary,
                    maxLines = 1
                )
                Text(
                    text = if (scientificSlide >= 0.5f) "1" else "1,000",
                    fontSize = if (compactStage) 22.sp else 34.sp,
                    fontWeight = FontWeight.Light,
                    color = themePalette.textPrimary,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = if (compactStage) 4.dp else 8.dp)
                    .clipToBounds()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = -scientificSlide * size.width
                            alpha = (1f - scientificSlide * 0.6f).coerceIn(0f, 1f)
                        },
                    verticalArrangement = Arrangement.spacedBy(keyGap, Alignment.Bottom)
                ) {
                    val basicRows = listOf(
                        listOf("C", "⌫", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "−"),
                        listOf("1", "2", "3", "+"),
                        listOf("0", ".", "=")
                    )
                    basicRows.forEachIndexed { rIdx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(keyGap)
                        ) {
                            row.forEachIndexed { cIdx, keyLabel ->
                                val isOp = cIdx == row.lastIndex
                                val isClear = rIdx == 0 && cIdx == 0
                                val keyWeight = if (rIdx == 4 && cIdx == 0) 2f else 1f
                                MiniKeyTile(
                                    label = keyLabel,
                                    palette = themePalette,
                                    isOperator = isOp,
                                    isClear = isClear,
                                    useBackspaceIcon = rIdx == 0 && cIdx == 1,
                                    compactStage = compactStage,
                                    modifier = Modifier
                                        .weight(keyWeight)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = (1f - scientificSlide) * size.width
                            alpha = scientificSlide.coerceIn(0f, 1f)
                        },
                    verticalArrangement = Arrangement.spacedBy(sciKeyGap, Alignment.Bottom)
                ) {
                    val sciRows = listOf(
                        listOf("sin", "cos", "tan", "ln", "log"),
                        listOf("√", "x²", "π", "e", "÷"),
                        listOf("7", "8", "9", "( )", "×"),
                        listOf("4", "5", "6", "C", "−"),
                        listOf("1", "2", "3", ".", "+"),
                        listOf("0", "00", "⌫", "^", "=")
                    )
                    sciRows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(sciKeyGap)
                        ) {
                            row.forEachIndexed { cIdx, keyLabel ->
                                val isOp = cIdx == row.lastIndex
                                MiniKeyTile(
                                    label = keyLabel,
                                    palette = themePalette,
                                    isOperator = isOp,
                                    isClear = keyLabel == "C",
                                    useBackspaceIcon = keyLabel == "⌫",
                                    compact = true,
                                    compactStage = compactStage,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactStage) 28.dp else 38.dp)
                    .clip(CircleShape)
                    .background(themePalette.keyNeutral)
                    .border(1.dp, themePalette.glassHighlight, CircleShape)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Icons.Outlined.Calculate to true,
                    Icons.Outlined.SwapHoriz to false,
                    Icons.Outlined.Science to false,
                    Icons.Outlined.Settings to false
                ).forEach { (icon, active) ->
                    Box(
                        modifier = Modifier
                            .size(if (compactStage) 20.dp else 26.dp)
                            .clip(CircleShape)
                            .background(if (active) themePalette.accent.copy(alpha = 0.16f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) themePalette.accent else themePalette.textSecondary,
                            modifier = Modifier.size(if (compactStage) 12.dp else 15.dp)
                        )
                    }
                }
            }
        }

        if (historySlide > 0.01f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = -(1f - historySlide) * size.height
                        alpha = (historySlide * 1.3f).coerceIn(0f, 1f)
                    }
                    .background(themePalette.background)
                    .padding(horizontal = stagePad, vertical = stagePad),
                verticalArrangement = Arrangement.spacedBy(if (compactStage) 6.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compactStage) 20.dp else 26.dp)
                        .clip(CircleShape)
                        .background(themePalette.segmentTrack)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (idx == 0) themePalette.segmentActive else Color.Transparent)
                        )
                    }
                }

                val historyCards = listOf(
                    "125 × 8" to "= 1,000",
                    "sin(90)" to "= 1",
                    "8 × 7" to "= 56",
                    "250 ÷ 4" to "= 62.5"
                )
                historyCards.forEach { (expr, res) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (compactStage) 10.dp else 16.dp))
                            .background(themePalette.surfaceGlassTop)
                            .border(
                                1.dp,
                                themePalette.glassHighlight,
                                RoundedCornerShape(if (compactStage) 10.dp else 16.dp)
                            )
                            .padding(
                                horizontal = if (compactStage) 8.dp else 12.dp,
                                vertical = if (compactStage) 6.dp else 10.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = expr,
                            fontSize = if (compactStage) 11.sp else 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = themePalette.textPrimary
                        )
                        Text(
                            text = res,
                            fontSize = if (compactStage) 10.sp else 13.sp,
                            color = themePalette.textSecondary
                        )
                    }
                }
            }
        }

        val (startPt, endPt) = when (step) {
            AutoSwipeStep.UP_THEME -> Offset(0.50f, 0.78f) to Offset(0.50f, 0.24f)
            AutoSwipeStep.DOWN_HISTORY -> Offset(0.50f, 0.24f) to Offset(0.50f, 0.78f)
            AutoSwipeStep.LEFT_SCIENTIFIC -> Offset(0.82f, 0.56f) to Offset(0.18f, 0.56f)
            AutoSwipeStep.RIGHT_BASIC -> Offset(0.18f, 0.56f) to Offset(0.82f, 0.56f)
        }
        AnimatedSwipeFinger(
            visible = progress in 0.02f..0.96f,
            startFraction = startPt,
            endFraction = endPt,
            progress = progress,
            accentColor = themePalette.accent
        )
    }
}

@Composable
private fun MiniKeyTile(
    label: String,
    palette: CalcColors,
    isOperator: Boolean,
    isClear: Boolean,
    useBackspaceIcon: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    compactStage: Boolean = false
) {
    val bg = if (isOperator) palette.accent else palette.keyNeutral
    val fg = when {
        isOperator -> Color.White
        isClear -> palette.clearBlue
        else -> palette.textPrimary
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, palette.keyBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (useBackspaceIcon) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(if (compact || compactStage) 10.dp else 13.dp)
            )
        } else {
            Text(
                text = label,
                fontSize = when {
                    compact && compactStage -> 8.sp
                    compact -> 9.5.sp
                    compactStage -> 10.sp
                    else -> 13.sp
                },
                fontWeight = if (isOperator || isClear) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AnimatedSwipeFinger(
    visible: Boolean,
    startFraction: Offset,
    endFraction: Offset,
    progress: Float,
    accentColor: Color
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val start = Offset(size.width * startFraction.x, size.height * startFraction.y)
            val end = Offset(size.width * endFraction.x, size.height * endFraction.y)
            val current = Offset(
                x = start.x + (end.x - start.x) * progress,
                y = start.y + (end.y - start.y) * progress
            )

            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.85f)),
                    start = start,
                    end = current
                ),
                start = start,
                end = current,
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )

            val pulseRadius = (14.dp + (4.dp * sin(progress * PI.toFloat()))).toPx()
            drawCircle(
                color = accentColor.copy(alpha = 0.26f),
                radius = pulseRadius,
                center = current
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = current
            )
            drawCircle(
                color = accentColor,
                radius = 6.dp.toPx(),
                center = current
            )
        }
    }
}

private fun lerpPalette(a: CalcColors, b: CalcColors, t: Float): CalcColors {
    val f = t.coerceIn(0f, 1f)
    return CalcColors(
        background = lerp(a.background, b.background, f),
        backgroundBottom = lerp(a.backgroundBottom, b.backgroundBottom, f),
        ambientBloomPrimary = lerp(a.ambientBloomPrimary, b.ambientBloomPrimary, f),
        ambientBloomSecondary = lerp(a.ambientBloomSecondary, b.ambientBloomSecondary, f),
        ambientBloomTertiary = lerp(a.ambientBloomTertiary, b.ambientBloomTertiary, f),
        surface = lerp(a.surface, b.surface, f),
        surfaceTranslucent = lerp(a.surfaceTranslucent, b.surfaceTranslucent, f),
        surfaceGlassTop = lerp(a.surfaceGlassTop, b.surfaceGlassTop, f),
        surfaceGlassBottom = lerp(a.surfaceGlassBottom, b.surfaceGlassBottom, f),
        pillGlassTop = lerp(a.pillGlassTop, b.pillGlassTop, f),
        pillGlassBottom = lerp(a.pillGlassBottom, b.pillGlassBottom, f),
        glassSpecularSheen = lerp(a.glassSpecularSheen, b.glassSpecularSheen, f),
        keyNeutral = lerp(a.keyNeutral, b.keyNeutral, f),
        keyNeutralBottom = lerp(a.keyNeutralBottom, b.keyNeutralBottom, f),
        keyBorder = lerp(a.keyBorder, b.keyBorder, f),
        keyBorderBottom = lerp(a.keyBorderBottom, b.keyBorderBottom, f),
        keyNeutralPressed = lerp(a.keyNeutralPressed, b.keyNeutralPressed, f),
        accent = lerp(a.accent, b.accent, f),
        accentGradientEnd = lerp(a.accentGradientEnd, b.accentGradientEnd, f),
        accentPressed = lerp(a.accentPressed, b.accentPressed, f),
        textPrimary = lerp(a.textPrimary, b.textPrimary, f),
        textSecondary = lerp(a.textSecondary, b.textSecondary, f),
        divider = lerp(a.divider, b.divider, f),
        segmentTrack = lerp(a.segmentTrack, b.segmentTrack, f),
        segmentActive = lerp(a.segmentActive, b.segmentActive, f),
        segmentActiveText = lerp(a.segmentActiveText, b.segmentActiveText, f),
        errorText = lerp(a.errorText, b.errorText, f),
        clearBlue = lerp(a.clearBlue, b.clearBlue, f),
        glassHighlight = lerp(a.glassHighlight, b.glassHighlight, f),
        glassRimBottom = lerp(a.glassRimBottom, b.glassRimBottom, f),
        softShadow = lerp(a.softShadow, b.softShadow, f),
        copyButtonIcon = lerp(a.copyButtonIcon, b.copyButtonIcon, f),
        isDark = if (f < 0.5f) a.isDark else b.isDark
    )
}
