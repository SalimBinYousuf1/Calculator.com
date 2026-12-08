package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CalcColors
import com.example.ui.theme.CalcTheme
import com.example.ui.theme.DarkCalcColors
import com.example.ui.theme.LightCalcColors
import com.example.ui.theme.OpticalRainGlassCalcColors
import com.example.ui.theme.PopupSurfaceTheme
import com.example.ui.theme.SoftNeumorphicCalcColors
import com.example.ui.theme.WarmSepiaCalcColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class GestureGuideStep {
    THEME,
    SCIENTIFIC,
    HISTORY,
    LANDSCAPE
}

private data class WhereChipData(
    val label: String,
    val supported: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GestureGuideDialog(
    onDismiss: () -> Unit
) {
    var selectedStep by remember { mutableStateOf(GestureGuideStep.THEME) }
    var isTryMode by remember { mutableStateOf(false) }
    var hasTriedCurrent by remember { mutableStateOf(false) }

    LaunchedEffect(selectedStep) {
        hasTriedCurrent = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PopupSurfaceTheme { popupColors ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val isCompactHeight = maxHeight < 580.dp
                val previewHeight = if (isCompactHeight) 168.dp else 206.dp
                val isLastStep = selectedStep == GestureGuideStep.LANDSCAPE

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = popupColors.surface,
                    contentColor = popupColors.textPrimary,
                    shadowElevation = 16.dp,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, popupColors.glassHighlight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp)
                        .heightIn(max = (maxHeight - 16.dp).coerceAtLeast(360.dp))
                        .testTag("gesture_guide_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header row with optional top-right Skip button on steps 0..2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.gesture_guide_title),
                                    style = CalcTheme.typography.screenTitle,
                                    color = popupColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.gesture_guide_subtitle),
                                    style = CalcTheme.typography.caption,
                                    color = popupColors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isLastStep) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button, onClick = onDismiss)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.gesture_guide_skip),
                                        style = CalcTheme.typography.segmentLabel,
                                        color = popupColors.accent,
                                        modifier = Modifier.testTag("gesture_guide_dismiss")
                                    )
                                }
                            }
                        }

                        // Selectable gesture tabs so user can choose any action directly
                        GestureStepTabRow(
                            selectedStep = selectedStep,
                            onSelectStep = { selectedStep = it }
                        )

                        // Auto Demo vs Try Swipe chooser
                        DemoTryModeToggle(
                            isTryMode = isTryMode,
                            onSelectMode = {
                                isTryMode = it
                                hasTriedCurrent = false
                            }
                        )

                        // Real-time animated & interactive phone mockup stage
                        RealTimeSwipeStage(
                            step = selectedStep,
                            isTryMode = isTryMode,
                            hasTried = hasTriedCurrent,
                            onTried = {
                                hasTriedCurrent = true
                            },
                            onAutoSwitchToTry = {
                                isTryMode = true
                                hasTriedCurrent = true
                            },
                            stageHeight = previewHeight
                        )

                        // Title + clear explanation for chosen swipe
                        val (stepTitle, stepDesc) = when (selectedStep) {
                            GestureGuideStep.THEME ->
                                stringResource(R.string.gesture_guide_theme_title) to stringResource(R.string.gesture_guide_theme_desc)
                            GestureGuideStep.SCIENTIFIC ->
                                stringResource(R.string.gesture_guide_scientific_title) to stringResource(R.string.gesture_guide_scientific_desc)
                            GestureGuideStep.HISTORY ->
                                stringResource(R.string.gesture_guide_history_title) to stringResource(R.string.gesture_guide_history_desc)
                            GestureGuideStep.LANDSCAPE ->
                                stringResource(R.string.gesture_guide_advanced_title) to stringResource(R.string.gesture_guide_advanced_desc)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stepTitle,
                                style = CalcTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                                color = popupColors.textPrimary
                            )
                            Text(
                                text = stepDesc,
                                style = CalcTheme.typography.caption,
                                color = popupColors.textSecondary
                            )
                        }

                        // Clear "Where it works" vs "Won't interrupt" chips
                        val whereChips = when (selectedStep) {
                            GestureGuideStep.THEME -> listOf(
                                WhereChipData(stringResource(R.string.gesture_guide_where_theme_yes_calc), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_theme_yes_adv), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_theme_yes_settings), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_theme_no), false)
                            )
                            GestureGuideStep.SCIENTIFIC -> listOf(
                                WhereChipData(stringResource(R.string.gesture_guide_where_sci_yes), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_sci_no), false)
                            )
                            GestureGuideStep.HISTORY -> listOf(
                                WhereChipData(stringResource(R.string.gesture_guide_where_hist_yes), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_hist_yes_close), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_hist_no), false)
                            )
                            GestureGuideStep.LANDSCAPE -> listOf(
                                WhereChipData(stringResource(R.string.gesture_guide_where_adv_yes_lift), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_adv_yes_shake), true),
                                WhereChipData(stringResource(R.string.gesture_guide_where_adv_yes_swipe), true)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.gesture_guide_where_label),
                                style = CalcTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = popupColors.textSecondary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                whereChips.forEach { chip ->
                                    WhereLocationChip(chip = chip)
                                }
                            }
                        }

                        // Step navigation controls: Back + Next / Got it
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedStep.ordinal > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .background(popupColors.pillGlassTop)
                                        .border(1.dp, popupColors.glassHighlight, CircleShape)
                                        .clickable(role = Role.Button) {
                                            selectedStep = GestureGuideStep.entries[selectedStep.ordinal - 1]
                                        }
                                        .testTag("gesture_guide_back"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.gesture_guide_back),
                                        style = CalcTheme.typography.segmentLabel,
                                        color = popupColors.textPrimary
                                    )
                                }
                            }

                            if (!isLastStep) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .background(popupColors.accent)
                                        .clickable(role = Role.Button) {
                                            selectedStep = GestureGuideStep.entries[selectedStep.ordinal + 1]
                                        }
                                        .testTag("gesture_guide_next"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.gesture_guide_next),
                                        style = CalcTheme.typography.segmentLabel.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(CircleShape)
                                        .background(popupColors.accent)
                                        .clickable(role = Role.Button, onClick = onDismiss)
                                        .testTag("gesture_guide_dismiss"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.gesture_guide_got_it),
                                        style = CalcTheme.typography.segmentLabel.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureStepTabRow(
    selectedStep: GestureGuideStep,
    onSelectStep: (GestureGuideStep) -> Unit
) {
    val colors = CalcTheme.colors
    val tabs = listOf(
        Triple(GestureGuideStep.THEME, Icons.Outlined.Palette, R.string.gesture_guide_tab_theme),
        Triple(GestureGuideStep.SCIENTIFIC, Icons.Outlined.Functions, R.string.gesture_guide_tab_scientific),
        Triple(GestureGuideStep.HISTORY, Icons.Outlined.History, R.string.gesture_guide_tab_history),
        Triple(GestureGuideStep.LANDSCAPE, Icons.Outlined.ScreenRotation, R.string.gesture_guide_tab_advanced)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.pillGlassBottom)
            .border(1.dp, colors.glassHighlight, RoundedCornerShape(16.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { index, (step, icon, labelRes) ->
            val selected = step == selectedStep
            val label = stringResource(labelRes)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (selected) colors.surface else Color.Transparent)
                    .then(
                        if (selected) Modifier.border(1.dp, colors.glassHighlight, RoundedCornerShape(13.dp))
                        else Modifier
                    )
                    .clickable(role = Role.Tab) { onSelectStep(step) }
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("gesture_tab_$index"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = CalcTheme.typography.caption.copy(
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DemoTryModeToggle(
    isTryMode: Boolean,
    onSelectMode: (Boolean) -> Unit
) {
    val colors = CalcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.pillGlassBottom)
            .border(1.dp, colors.glassHighlight, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val items = listOf(
            Triple(false, Icons.Outlined.ArrowUpward, R.string.gesture_guide_mode_demo to "gesture_mode_demo"),
            Triple(true, Icons.Outlined.TouchApp, R.string.gesture_guide_mode_try to "gesture_mode_try")
        )
        items.forEach { (tryFlag, icon, labelPair) ->
            val (labelRes, tag) = labelPair
            val selected = isTryMode == tryFlag
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelectMode(tryFlag) }
                    .padding(horizontal = 8.dp)
                    .testTag(tag),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(labelRes),
                    style = CalcTheme.typography.caption.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) colors.accent else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RealTimeSwipeStage(
    step: GestureGuideStep,
    isTryMode: Boolean,
    hasTried: Boolean,
    onTried: () -> Unit,
    onAutoSwitchToTry: () -> Unit,
    stageHeight: Dp
) {
    val colors = CalcTheme.colors
    val reduceMotion = isReduceMotionEnabled()
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "gesture_guide_loop")
    val loopPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loop_phase"
    )
    val effectivePhase = if (reduceMotion) 0.45f else loopPhase

    // Interactive try-it state
    var tryThemeIndex by remember(step) { mutableIntStateOf(0) }
    var tryScientificOpen by remember(step) { mutableStateOf(false) }
    var tryHistoryOpen by remember(step) { mutableStateOf(false) }
    var tryLandscapeReturned by remember(step) { mutableStateOf(false) }
    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(step, isTryMode) {
        dragOffsetX.snapTo(0f)
        dragOffsetY.snapTo(0f)
        dragAccumX = 0f
        dragAccumY = 0f
        tryScientificOpen = false
        tryHistoryOpen = false
        tryLandscapeReturned = false
    }

    val tryPrompt = when {
        hasTried -> stringResource(R.string.gesture_guide_tried_feedback)
        step == GestureGuideStep.THEME -> stringResource(R.string.gesture_guide_try_up)
        step == GestureGuideStep.SCIENTIFIC -> stringResource(R.string.gesture_guide_try_horiz)
        step == GestureGuideStep.HISTORY -> stringResource(R.string.gesture_guide_try_down)
        else -> stringResource(R.string.gesture_guide_try_adv)
    }

    val directionBadgeIcon: ImageVector = when (step) {
        GestureGuideStep.THEME -> Icons.Outlined.ArrowUpward
        GestureGuideStep.SCIENTIFIC -> Icons.Outlined.SwapHoriz
        GestureGuideStep.HISTORY -> Icons.Outlined.ArrowDownward
        GestureGuideStep.LANDSCAPE -> Icons.Outlined.ScreenRotation
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.pillGlassBottom, colors.pillGlassTop)
                )
            )
            .border(1.dp, colors.glassHighlight, RoundedCornerShape(22.dp))
            .pointerInput(step) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                        scope.launch {
                            dragOffsetX.snapTo(dragAccumX.coerceIn(-120f, 120f))
                            dragOffsetY.snapTo(dragAccumY.coerceIn(-120f, 120f))
                        }
                    },
                    onDragEnd = {
                        val threshold = 42f
                        when (step) {
                            GestureGuideStep.THEME -> if (dragAccumY < -threshold) {
                                tryThemeIndex = (tryThemeIndex + 1) % 5
                                onAutoSwitchToTry()
                                onTried()
                            }
                            GestureGuideStep.SCIENTIFIC -> if (abs(dragAccumX) > threshold) {
                                tryScientificOpen = !tryScientificOpen
                                onAutoSwitchToTry()
                                onTried()
                            }
                            GestureGuideStep.HISTORY -> if (dragAccumY > threshold) {
                                tryHistoryOpen = !tryHistoryOpen
                                onAutoSwitchToTry()
                                onTried()
                            }
                            GestureGuideStep.LANDSCAPE -> if (dragAccumX > threshold || dragAccumY < -threshold) {
                                tryLandscapeReturned = !tryLandscapeReturned
                                onAutoSwitchToTry()
                                onTried()
                            }
                        }
                        scope.launch {
                            launch { dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                            launch { dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                        }
                    }
                )
            }
            .testTag("gesture_preview_stage"),
        contentAlignment = Alignment.Center
    ) {
        // Real-time mini phone device frame inside stage
        when (step) {
            GestureGuideStep.THEME -> MiniThemePreviewPhone(
                isTryMode = isTryMode,
                phase = effectivePhase,
                tryThemeIndex = tryThemeIndex,
                liveDragY = dragOffsetY.value
            )
            GestureGuideStep.SCIENTIFIC -> MiniScientificPreviewPhone(
                isTryMode = isTryMode,
                phase = effectivePhase,
                tryScientificOpen = tryScientificOpen,
                liveDragX = dragOffsetX.value
            )
            GestureGuideStep.HISTORY -> MiniHistoryPreviewPhone(
                isTryMode = isTryMode,
                phase = effectivePhase,
                tryHistoryOpen = tryHistoryOpen,
                liveDragY = dragOffsetY.value
            )
            GestureGuideStep.LANDSCAPE -> MiniLandscapePreviewPhone(
                isTryMode = isTryMode,
                phase = effectivePhase,
                tryReturned = tryLandscapeReturned,
                liveDragX = dragOffsetX.value
            )
        }

        // Top-left live status badge
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(CircleShape)
                .background(colors.surface.copy(alpha = 0.90f))
                .border(1.dp, colors.glassHighlight, CircleShape)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (hasTried) Icons.Outlined.Check else directionBadgeIcon,
                contentDescription = null,
                tint = if (hasTried) Color(0xFF1F9D55) else colors.accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (isTryMode || hasTried) tryPrompt else stringResource(R.string.gesture_guide_mode_demo),
                style = CalcTheme.typography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                color = if (hasTried) Color(0xFF1F9D55) else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (hasTried) Modifier.testTag("gesture_try_feedback") else Modifier
            )
        }
    }
}

@Composable
private fun MiniThemePreviewPhone(
    isTryMode: Boolean,
    phase: Float,
    tryThemeIndex: Int,
    liveDragY: Float
) {
    val previewPalettes: List<Pair<String, CalcColors>> = remember {
        listOf(
            "Light" to LightCalcColors,
            "Dark" to DarkCalcColors,
            "Rain Glass" to OpticalRainGlassCalcColors,
            "Neumorphic" to SoftNeumorphicCalcColors,
            "Warm Sepia" to WarmSepiaCalcColors
        )
    }

    // In Auto Demo: phase smoothly transitions through themes after each upward swipe
    val swipeActiveProgress = if (!isTryMode) {
        when {
            phase < 0.14f -> 0f
            phase < 0.44f -> FastOutSlowInEasing.transform((phase - 0.14f) / 0.30f)
            phase < 0.56f -> 1f
            phase < 0.86f -> FastOutSlowInEasing.transform((phase - 0.56f) / 0.30f)
            else -> 1f
        }
    } else 0f

    val pairIndex = if (!isTryMode) {
        if (phase < 0.50f) 0 else 1
    } else {
        tryThemeIndex
    }

    val fromPalette = previewPalettes[pairIndex % previewPalettes.size].second
    val toPalette = previewPalettes[(pairIndex + 1) % previewPalettes.size].second
    val blendFraction = if (!isTryMode) {
        when {
            phase < 0.22f -> 0f
            phase < 0.44f -> FastOutSlowInEasing.transform((phase - 0.22f) / 0.22f)
            phase < 0.64f -> 0f
            phase < 0.86f -> FastOutSlowInEasing.transform((phase - 0.64f) / 0.22f)
            else -> 1f
        }
    } else {
        ((-liveDragY) / 90f).coerceIn(0f, 1f)
    }

    val bgColor = lerp(fromPalette.background, toPalette.background, blendFraction)
    val cardColor = lerp(fromPalette.keyNeutral, toPalette.keyNeutral, blendFraction)
    val textColor = lerp(fromPalette.textPrimary, toPalette.textPrimary, blendFraction)
    val accentColor = lerp(fromPalette.accent, toPalette.accent, blendFraction)
    val themeName = if (blendFraction > 0.55f) {
        previewPalettes[(pairIndex + 1) % previewPalettes.size].first
    } else {
        previewPalettes[pairIndex % previewPalettes.size].first
    }

    Box(
        modifier = Modifier
            .width(114.dp)
            .height(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Live Theme name pill inside mini phone
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = themeName,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1
                )
            }

            Text(
                text = "1,024",
                fontSize = 18.sp,
                fontWeight = FontWeight.Light,
                color = textColor,
                modifier = Modifier.align(Alignment.End)
            )

            // Mini 4x3 keypad with highlighted active swipe zone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(3) { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(4) { colIdx ->
                            val isOp = colIdx == 3
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(17.dp)
                                    .clip(CircleShape)
                                    .background(if (isOp) accentColor else cardColor)
                            )
                        }
                    }
                }
            }

            // Floating bottom pill matching digit keys
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(cardColor)
            )
        }

        if (!isTryMode) {
            val fingerVisible = (phase in 0.12f..0.46f) || (phase in 0.54f..0.88f)
            val fingerProgress = if (phase < 0.50f) {
                ((phase - 0.12f) / 0.34f).coerceIn(0f, 1f)
            } else {
                ((phase - 0.54f) / 0.34f).coerceIn(0f, 1f)
            }
            SwipeFingerOverlay(
                visible = fingerVisible,
                startFraction = Offset(0.50f, 0.80f),
                endFraction = Offset(0.50f, 0.28f),
                progress = FastOutSlowInEasing.transform(fingerProgress),
                accentColor = accentColor
            )
        } else {
            StaticSwipeHintArrow(
                direction = GestureGuideStep.THEME,
                accentColor = accentColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun MiniScientificPreviewPhone(
    isTryMode: Boolean,
    phase: Float,
    tryScientificOpen: Boolean,
    liveDragX: Float
) {
    val colors = CalcTheme.colors
    val targetFraction = when {
        isTryMode -> {
            val base = if (tryScientificOpen) 1f else 0f
            (base - (liveDragX / 90f)).coerceIn(0f, 1f)
        }
        phase < 0.14f -> 0f
        phase < 0.38f -> FastOutSlowInEasing.transform((phase - 0.14f) / 0.24f)
        phase < 0.66f -> 1f
        phase < 0.88f -> 1f - FastOutSlowInEasing.transform((phase - 0.66f) / 0.22f)
        else -> 0f
    }
    val slideFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 80),
        label = "sci_slide"
    )

    Box(
        modifier = Modifier
            .width(114.dp)
            .height(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.background)
            .border(2.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(8.dp)
            .clipToBounds()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Basic | Scientific top segmented pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(colors.pillGlassBottom)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (slideFraction < 0.5f) colors.accent else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Basic",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (slideFraction < 0.5f) Color.White else colors.textSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (slideFraction >= 0.5f) colors.accent else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sci",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (slideFraction >= 0.5f) Color.White else colors.textSecondary
                    )
                }
            }

            Text(
                text = if (slideFraction >= 0.5f) "sin(90)" else "125 × 8",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.End)
            )

            // Sliding Dual Pane: Basic vs Scientific
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .clipToBounds()
            ) {
                // Basic Mini Grid
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = -slideFraction * size.width
                            alpha = 1f - slideFraction * 0.4f
                        },
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom)
                ) {
                    repeat(3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            repeat(4) { col ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(17.dp)
                                        .clip(CircleShape)
                                        .background(if (col == 3) colors.accent else colors.keyNeutral)
                                )
                            }
                        }
                    }
                }

                // Scientific Mini Grid sliding in from right
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = (1f - slideFraction) * size.width
                            alpha = slideFraction.coerceAtLeast(0.05f)
                        },
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom)
                ) {
                    val sciRowLabels = listOf("sin", "cos", "tan", "π", "√")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        sciRowLabels.forEach { fn ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(15.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(colors.surfaceGlassTop),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(fn, fontSize = 6.sp, color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    repeat(2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(5) { col ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(16.dp)
                                        .clip(CircleShape)
                                        .background(if (col == 4) colors.accent else colors.keyNeutral)
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(colors.keyNeutral)
            )
        }

        if (!isTryMode) {
            val fingerInPhase1 = phase in 0.12f..0.40f
            val fingerInPhase2 = phase in 0.64f..0.90f
            if (fingerInPhase1) {
                val p = FastOutSlowInEasing.transform(((phase - 0.12f) / 0.28f).coerceIn(0f, 1f))
                SwipeFingerOverlay(
                    visible = true,
                    startFraction = Offset(0.80f, 0.56f),
                    endFraction = Offset(0.20f, 0.56f),
                    progress = p,
                    accentColor = colors.accent
                )
            } else if (fingerInPhase2) {
                val p = FastOutSlowInEasing.transform(((phase - 0.64f) / 0.26f).coerceIn(0f, 1f))
                SwipeFingerOverlay(
                    visible = true,
                    startFraction = Offset(0.22f, 0.56f),
                    endFraction = Offset(0.80f, 0.56f),
                    progress = p,
                    accentColor = colors.accent
                )
            }
        } else {
            StaticSwipeHintArrow(
                direction = GestureGuideStep.SCIENTIFIC,
                accentColor = colors.accent,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun MiniHistoryPreviewPhone(
    isTryMode: Boolean,
    phase: Float,
    tryHistoryOpen: Boolean,
    liveDragY: Float
) {
    val colors = CalcTheme.colors
    val targetOpen = when {
        isTryMode -> {
            val base = if (tryHistoryOpen) 1f else 0f
            val delta = (liveDragY / 90f)
            if (tryHistoryOpen) (1f - delta.coerceAtLeast(0f)).coerceIn(0f, 1f) else delta.coerceIn(0f, 1f)
        }
        phase < 0.14f -> 0f
        phase < 0.42f -> FastOutSlowInEasing.transform((phase - 0.14f) / 0.28f)
        phase < 0.64f -> 1f
        phase < 0.88f -> 1f - FastOutSlowInEasing.transform((phase - 0.64f) / 0.24f)
        else -> 0f
    }

    Box(
        modifier = Modifier
            .width(114.dp)
            .height(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.background)
            .border(2.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clipToBounds()
    ) {
        // Underlying Calculator Screen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "8 × 7",
                fontSize = 10.sp,
                color = colors.textSecondary,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .align(Alignment.End)
            )
            Text(
                text = "56",
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.End)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(4) { col ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(CircleShape)
                                    .background(if (col == 3) colors.accent else colors.keyNeutral)
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(colors.keyNeutral)
            )
        }

        // Sliding History Drawer
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = -(1f - targetOpen) * size.height
                    alpha = (targetOpen * 1.4f).coerceIn(0f, 1f)
                }
                .background(colors.surface)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "History",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text("All", fontSize = 7.sp, color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            }
            listOf("8 × 7 = 56", "2 m → 6.56 ft", "sin(30) = 0.5").forEach { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keyNeutral)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = item,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        if (!isTryMode) {
            val fingerInOpen = phase in 0.12f..0.44f
            val fingerInClose = phase in 0.62f..0.90f
            if (fingerInOpen) {
                val p = FastOutSlowInEasing.transform(((phase - 0.12f) / 0.32f).coerceIn(0f, 1f))
                SwipeFingerOverlay(
                    visible = true,
                    startFraction = Offset(0.50f, 0.24f),
                    endFraction = Offset(0.50f, 0.78f),
                    progress = p,
                    accentColor = colors.accent
                )
            } else if (fingerInClose) {
                val p = FastOutSlowInEasing.transform(((phase - 0.62f) / 0.28f).coerceIn(0f, 1f))
                SwipeFingerOverlay(
                    visible = true,
                    startFraction = Offset(0.50f, 0.24f),
                    endFraction = Offset(0.50f, 0.78f),
                    progress = p,
                    accentColor = colors.accent
                )
            }
        } else {
            StaticSwipeHintArrow(
                direction = GestureGuideStep.HISTORY,
                accentColor = colors.accent,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun MiniLandscapePreviewPhone(
    isTryMode: Boolean,
    phase: Float,
    tryReturned: Boolean,
    liveDragX: Float
) {
    val colors = CalcTheme.colors
    val morph = when {
        isTryMode -> {
            val base = if (tryReturned) 1f else 0f
            (base + (liveDragX / 90f)).coerceIn(0f, 1f)
        }
        phase < 0.20f -> 0f
        phase < 0.55f -> FastOutSlowInEasing.transform((phase - 0.20f) / 0.35f)
        phase < 0.85f -> 1f
        else -> 1f - FastOutSlowInEasing.transform((phase - 0.85f) / 0.15f)
    }

    val targetRotation = -90f * (1f - morph)
    val smoothRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 80),
        label = "mini_rotation"
    )
    // Gentle shake wiggle before returning (phase 0.16..0.28)
    val wiggle = if (!isTryMode && phase in 0.15f..0.28f) {
        sin(((phase - 0.15f) / 0.13f) * 4f * PI).toFloat() * 5f
    } else 0f

    Box(
        modifier = Modifier
            .size(168.dp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(148.dp)
                .graphicsLayer {
                    rotationZ = smoothRotation + wiggle
                }
                .clip(RoundedCornerShape(18.dp))
                .background(colors.background)
                .border(2.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(7.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (morph > 0.5f) "Basic" else "Advanced",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }

                Text(
                    text = if (morph > 0.5f) "0" else "120",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Light,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.End)
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(4) { col ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(14.dp)
                                        .clip(CircleShape)
                                        .background(if (col == 3) colors.accent else colors.keyNeutral)
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(colors.keyNeutral)
                )
            }
        }

        if (!isTryMode && phase in 0.25f..0.58f) {
            val p = FastOutSlowInEasing.transform(((phase - 0.25f) / 0.33f).coerceIn(0f, 1f))
            SwipeFingerOverlay(
                visible = true,
                startFraction = Offset(0.24f, 0.72f),
                endFraction = Offset(0.76f, 0.72f),
                progress = p,
                accentColor = colors.accent
            )
        }
    }
}

@Composable
private fun SwipeFingerOverlay(
    visible: Boolean,
    startFraction: Offset,
    endFraction: Offset,
    progress: Float,
    accentColor: Color
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(100)),
        exit = fadeOut(tween(120))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val start = Offset(size.width * startFraction.x, size.height * startFraction.y)
            val end = Offset(size.width * endFraction.x, size.height * endFraction.y)
            val current = Offset(
                x = start.x + (end.x - start.x) * progress,
                y = start.y + (end.y - start.y) * progress
            )

            // Trail line behind finger
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.75f)),
                    start = start,
                    end = current
                ),
                start = start,
                end = current,
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Soft glowing touch ripple halo
            val pulseRadius = (13.dp + (4.dp * sin(progress * PI.toFloat()))).toPx()
            drawCircle(
                color = accentColor.copy(alpha = 0.24f),
                radius = pulseRadius,
                center = current
            )
            // Crisp white ring + inner blue/accent fingertip core
            drawCircle(
                color = Color.White,
                radius = 8.5.dp.toPx(),
                center = current
            )
            drawCircle(
                color = accentColor,
                radius = 5.5.dp.toPx(),
                center = current
            )
        }
    }
}

@Composable
private fun StaticSwipeHintArrow(
    direction: GestureGuideStep,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(44.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path()
        when (direction) {
            GestureGuideStep.THEME -> {
                path.moveTo(cx, size.height * 0.8f)
                path.lineTo(cx, size.height * 0.2f)
                path.moveTo(cx - 10.dp.toPx(), size.height * 0.38f)
                path.lineTo(cx, size.height * 0.2f)
                path.lineTo(cx + 10.dp.toPx(), size.height * 0.38f)
            }
            GestureGuideStep.SCIENTIFIC -> {
                path.moveTo(size.width * 0.15f, cy)
                path.lineTo(size.width * 0.85f, cy)
                path.moveTo(size.width * 0.30f, cy - 8.dp.toPx())
                path.lineTo(size.width * 0.15f, cy)
                path.lineTo(size.width * 0.30f, cy + 8.dp.toPx())
                path.moveTo(size.width * 0.70f, cy - 8.dp.toPx())
                path.lineTo(size.width * 0.85f, cy)
                path.lineTo(size.width * 0.70f, cy + 8.dp.toPx())
            }
            GestureGuideStep.HISTORY -> {
                path.moveTo(cx, size.height * 0.2f)
                path.lineTo(cx, size.height * 0.8f)
                path.moveTo(cx - 10.dp.toPx(), size.height * 0.62f)
                path.lineTo(cx, size.height * 0.8f)
                path.lineTo(cx + 10.dp.toPx(), size.height * 0.62f)
            }
            GestureGuideStep.LANDSCAPE -> {
                path.moveTo(size.width * 0.2f, cy)
                path.lineTo(size.width * 0.8f, cy)
                path.moveTo(size.width * 0.62f, cy - 10.dp.toPx())
                path.lineTo(size.width * 0.8f, cy)
                path.lineTo(size.width * 0.62f, cy + 10.dp.toPx())
            }
        }
        drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.72f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun WhereLocationChip(chip: WhereChipData) {
    val colors = CalcTheme.colors
    val tint = if (chip.supported) colors.accent else colors.textSecondary
    val bg = if (chip.supported) colors.accent.copy(alpha = 0.12f) else colors.pillGlassBottom
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 1.dp,
                color = if (chip.supported) colors.accent.copy(alpha = 0.25f) else colors.glassHighlight,
                shape = CircleShape
            )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (chip.supported) Icons.Outlined.Check else Icons.Outlined.Close,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = chip.label,
            style = CalcTheme.typography.caption.copy(
                fontSize = 11.sp,
                fontWeight = if (chip.supported) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (chip.supported) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
