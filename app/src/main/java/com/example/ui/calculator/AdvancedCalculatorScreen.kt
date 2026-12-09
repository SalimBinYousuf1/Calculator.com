package com.example.ui.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.expression.BinaryOp
import com.example.core.expression.ConstSymbol
import com.example.core.expression.PostfixOp
import com.example.core.expression.PrefixFunc
import com.example.core.math.AngleMode
import com.example.core.math.CalcError
import com.example.core.sensors.LiftToPortraitDetector
import com.example.core.sensors.ShakeDetector
import com.example.data.prefs.UserSettings
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyType
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AdvancedCalculatorScreen(
    viewModel: CalculatorViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp,
    onShakeToBasic: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnShake by rememberUpdatedState(onShakeToBasic)
    val haptic = LocalHapticFeedback.current
    val reduceMotion = isReduceMotionEnabled()

    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager != null && accelerometer != null) {
            val shakeDetector = ShakeDetector(onShake = { latestOnShake() })
            val liftDetector = LiftToPortraitDetector(onLiftToPortrait = { latestOnShake() })
            var registered = false
            val registerIfNeeded = {
                if (!registered) {
                    shakeDetector.reset()
                    liftDetector.reset()
                    val shakeOk = sensorManager.registerListener(
                        shakeDetector,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_GAME
                    )
                    val liftOk = sensorManager.registerListener(
                        liftDetector,
                        accelerometer,
                        SensorManager.SENSOR_DELAY_GAME
                    )
                    registered = shakeOk || liftOk
                }
            }
            val unregisterIfNeeded = {
                if (registered) {
                    sensorManager.unregisterListener(shakeDetector)
                    sensorManager.unregisterListener(liftDetector)
                    registered = false
                }
            }

            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                registerIfNeeded()
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> registerIfNeeded()
                    Lifecycle.Event.ON_PAUSE -> unregisterIfNeeded()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregisterIfNeeded()
            }
        } else {
            onDispose { }
        }
    }

    val shakeOffset = remember { Animatable(0f) }
    val resultAlpha = remember { Animatable(1f) }

    LaunchedEffect(state.errorTriggerCount) {
        if (state.errorTriggerCount > 0) {
            if (settings.haptics) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (!reduceMotion) {
                shakeOffset.snapTo(0f)
                repeat(2) {
                    shakeOffset.animateTo(16f, tween(75))
                    shakeOffset.animateTo(-16f, tween(75))
                }
                shakeOffset.animateTo(0f, tween(50))
            }
        }
    }

    LaunchedEffect(state.resultFadeTrigger) {
        if (state.resultFadeTrigger > 0 && !reduceMotion) {
            resultAlpha.snapTo(0.3f)
            resultAlpha.animateTo(1f, tween(150))
        }
    }

    var actualScrolledHorizontalPx by remember { mutableFloatStateOf(0f) }
    val advSwipeNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                actualScrolledHorizontalPx += abs(consumed.x)
                return Offset.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(bottom = bottomBarClearance)
            .nestedScroll(advSwipeNestedScroll)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    actualScrolledHorizontalPx = 0f
                    val pointerId = down.id
                    var prevPos = down.position
                    var totalDx = 0f
                    var totalDy = 0f

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Final)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        totalDx += change.position.x - prevPos.x
                        totalDy += change.position.y - prevPos.y
                        prevPos = change.position
                    }

                    val minSwipePx = 72.dp.toPx()
                    val didNotActuallyScroll = actualScrolledHorizontalPx < abs(totalDx) * 0.25f
                    if (abs(totalDx) > minSwipePx &&
                        abs(totalDx) > abs(totalDy) * 1.35f &&
                        didNotActuallyScroll
                    ) {
                        latestOnShake()
                    }
                }
            }
    ) {
        val availWidth = this@BoxWithConstraints.maxWidth
        val availHeight = this@BoxWithConstraints.maxHeight
        val isWideLandscape = availWidth >= availHeight && availWidth >= 560.dp
        val showCopy = state.activeError == null && state.previewError == null &&
            (state.expressionText.isNotEmpty() || state.displayValue != "0" || state.justEvaluated)

        if (isWideLandscape) {
            val isTightHeight = availHeight < 420.dp
            val gap = when {
                availHeight < 340.dp -> 4.dp
                isTightHeight -> 5.dp
                else -> 7.dp
            }
            val displayReserve = (availHeight * 0.24f).coerceIn(72.dp, 120.dp)
            val keypadHeight = (availHeight - displayReserve - 12.dp).coerceAtLeast(170.dp)
            val rowHeight = ((keypadHeight - gap * 4) / 5f).coerceIn(30.dp, 68.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (availWidth < 620.dp) 10.dp else 14.dp, vertical = if (isTightHeight) 4.dp else 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                AdvancedDisplayHeader(
                    state = state,
                    showCopyButton = showCopy,
                    compact = isTightHeight,
                    shakeOffsetPx = shakeOffset.value,
                    resultAlpha = resultAlpha.value,
                    onToggleAngleMode = { viewModel.toggleAngleMode() },
                    onCopyDisplay = { copyAdvToClipboard(context, state.displayValue) },
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.height(if (isTightHeight) 4.dp else 8.dp))

                LandscapeTenColumnKeypad(
                    state = state,
                    rowHeight = rowHeight,
                    gap = gap,
                    hapticsEnabled = settings.haptics,
                    viewModel = viewModel
                )
            }
        } else {
            val horizontalPad = if (availWidth < 360.dp) 10.dp else 14.dp
            val gap = if (availHeight < 640.dp) 5.dp else 6.dp
            val displayReserve = (availHeight * 0.20f).coerceIn(74.dp, 124.dp)
            val idealRowHeight = ((availHeight - displayReserve - 24.dp - gap * 9) / 10f)
                .coerceIn(36.dp, 50.dp)
            val neededScroll = availHeight < (displayReserve + idealRowHeight * 10 + gap * 9 + 24.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (neededScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = horizontalPad, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                AdvancedDisplayHeader(
                    state = state,
                    showCopyButton = showCopy,
                    compact = availHeight < 580.dp,
                    shakeOffsetPx = shakeOffset.value,
                    resultAlpha = resultAlpha.value,
                    onToggleAngleMode = { viewModel.toggleAngleMode() },
                    onCopyDisplay = { copyAdvToClipboard(context, state.displayValue) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                PortraitFallbackAdvancedKeypad(
                    state = state,
                    rowHeight = idealRowHeight,
                    gap = gap,
                    hapticsEnabled = settings.haptics,
                    viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AdvancedDisplayHeader(
    state: CalculatorUiState,
    showCopyButton: Boolean,
    compact: Boolean,
    shakeOffsetPx: Float,
    resultAlpha: Float,
    onToggleAngleMode: () -> Unit,
    onCopyDisplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val typography = CalcTheme.typography

    val errorReason = when (state.activeError) {
        CalcError.DivisionByZero -> stringResource(R.string.error_reason_div_zero)
        CalcError.Undefined -> stringResource(R.string.error_reason_undefined)
        CalcError.NotARealNumber -> stringResource(R.string.error_reason_not_real)
        CalcError.LogPositive -> stringResource(R.string.error_reason_log_positive)
        CalcError.TanUndefined -> stringResource(R.string.error_reason_tan_undefined)
        CalcError.FactorialDomain -> stringResource(R.string.error_reason_factorial)
        CalcError.CombinatoricsDomain -> stringResource(R.string.error_reason_combinatorics)
        CalcError.Overflow -> stringResource(R.string.error_reason_overflow)
        CalcError.CheckParentheses -> stringResource(R.string.error_reason_parens)
        CalcError.MissingNumber -> stringResource(R.string.error_reason_missing_number)
        null -> null
    }

    val mainText = when {
        state.activeError == CalcError.Overflow -> stringResource(R.string.error_overflow)
        state.activeError != null -> stringResource(R.string.error_title)
        state.previewError == CalcError.Overflow -> stringResource(R.string.error_overflow)
        else -> state.displayValue
    }

    val secondaryLine = when {
        errorReason != null -> errorReason
        state.underflowNotice -> stringResource(R.string.error_reason_underflow)
        state.historyMismatchNotice -> stringResource(R.string.history_different_settings)
        else -> state.expressionText
    }

    val displayScrollState = rememberScrollState()
    val exprScrollState = rememberScrollState()
    val isEnteringPlainDigits = state.expressionText.isEmpty() && !state.justEvaluated && state.activeError == null

    LaunchedEffect(mainText, isEnteringPlainDigits, displayScrollState.maxValue) {
        if (isEnteringPlainDigits) {
            displayScrollState.scrollTo(displayScrollState.maxValue)
        } else {
            displayScrollState.scrollTo(0)
        }
    }
    LaunchedEffect(secondaryLine, exprScrollState.maxValue) {
        if (errorReason == null && !state.historyMismatchNotice) {
            exprScrollState.scrollTo(exprScrollState.maxValue)
        }
    }

    val mainFontSize = when {
        compact && mainText.length > 14 -> 24.sp
        compact -> 30.sp
        mainText.length > 14 -> 32.sp
        mainText.length > 9 -> 40.sp
        else -> 46.sp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { if (showCopyButton) onCopyDisplay() }
            )
            .padding(horizontal = 4.dp)
            .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) },
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val angleLabel = if (state.angleMode == AngleMode.DEG) {
                    stringResource(R.string.angle_deg)
                } else {
                    stringResource(R.string.angle_rad)
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = if (compact) 34.dp else 40.dp)
                        .sleekPillButton(CircleShape)
                        .clickable(onClick = onToggleAngleMode, role = Role.Button)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("adv_angle_mode_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = angleLabel,
                        style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }

                if (state.secondFunctionMode) {
                    Box(
                        modifier = Modifier
                            .sleekPillButton(CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("adv_2nd_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "2ⁿᵈ",
                            style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }

                if (state.hasMemory && state.memoryDisplayValue != null) {
                    Box(
                        modifier = Modifier
                            .sleekPillButton(CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("adv_memory_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "M: ${state.memoryDisplayValue}",
                            style = typography.caption.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (errorReason != null || state.historyMismatchNotice) {
                Text(
                    text = secondaryLine,
                    style = typography.caption.copy(fontSize = if (compact) 13.sp else 16.sp),
                    color = if (errorReason != null) colors.errorText else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adv_expression_text")
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(exprScrollState),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = secondaryLine,
                        style = typography.expression.copy(
                            fontSize = if (compact) 16.sp else 20.sp,
                            lineHeight = if (compact) 20.sp else 24.sp
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("adv_expression_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (compact) 2.dp else 4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCopyButton) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 40.dp else 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCopyDisplay, role = Role.Button)
                        .testTag("adv_copy_result_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 30.dp else 34.dp)
                            .sleekPillButton(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = colors.copyButtonIcon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(displayScrollState),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = mainText,
                    style = typography.displayMain.copy(
                        fontSize = mainFontSize,
                        lineHeight = mainFontSize * 1.12f
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .graphicsLayer { alpha = resultAlpha }
                        .semantics {
                            liveRegion = if (errorReason != null) LiveRegionMode.Assertive else LiveRegionMode.Polite
                            contentDescription = mainText
                        }
                        .testTag("adv_display_text")
                )
            }
        }
    }
}

@Composable
private fun LandscapeTenColumnKeypad(
    state: CalculatorUiState,
    rowHeight: Dp,
    gap: Dp,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val colors = CalcTheme.colors
    val is2nd = state.secondFunctionMode
    val angleLabel = if (state.angleMode == AngleMode.DEG) {
        stringResource(R.string.angle_deg)
    } else {
        stringResource(R.string.angle_rad)
    }
    val sciFontSp = (rowHeight.value * 0.30f).coerceIn(10.5f, 14.5f).sp
    val digitFontSp = (rowHeight.value * 0.42f).coerceIn(13.5f, 20f).sp
    val sciStyle = CalcTheme.typography.keyLabelFunction.copy(fontSize = sciFontSp, lineHeight = sciFontSp * 1.15f)
    val digitStyle = CalcTheme.typography.keyLabelSmall.copy(fontSize = digitFontSp, lineHeight = digitFontSp * 1.15f)
    val radius = (rowHeight * 0.42f).coerceIn(10.dp, 22.dp)
    val iconSize = (rowHeight * 0.44f).coerceIn(14.dp, 22.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // Row 1: ( ) mc m+ m- mr | C Del % ÷
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("(", stringResource(R.string.cd_key_open_paren), { viewModel.onOpenParen() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_open_paren")
            AdvSciKey(")", stringResource(R.string.cd_key_close_paren), { viewModel.onCloseParen() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_close_paren")
            AdvSciKey("mc", stringResource(R.string.cd_key_mc), { viewModel.onMemoryClear() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mc")
            AdvSciKey("m+", stringResource(R.string.cd_key_mplus), { viewModel.onMemoryAdd() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mplus")
            AdvSciKey("m−", stringResource(R.string.cd_key_mminus), { viewModel.onMemorySubtract() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mminus")
            AdvSciKey("mr", stringResource(R.string.cd_key_mr), { viewModel.onMemoryRecall() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, isActive = state.hasMemory, testTag = "adv_key_mr")

            Spacer(modifier = Modifier.width(3.dp))

            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.FUNCTION, { viewModel.onAllClear() }, Modifier.weight(1f).height(rowHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, contentColorOverride = colors.clearBlue, testTag = "adv_key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.FUNCTION, { viewModel.onBackspace() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, iconOverride = Icons.AutoMirrored.Outlined.Backspace, iconSize = iconSize, contentColorOverride = colors.errorText, testTag = "adv_key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.FUNCTION, { viewModel.onPercent() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_percent")
            CalcKey("÷", stringResource(R.string.cd_key_divide), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.DIV) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_div")
        }

        // Row 2: 2nd, x²/x³, xʸ/ʸ√x, eˣ/2ˣ, 10ˣ/logᵧ, ⌫ | 7 8 9 ×
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("2ⁿᵈ", stringResource(R.string.cd_key_2nd), { viewModel.toggleSecondFunction() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, isActive = is2nd, testTag = "adv_key_2nd")
            AdvSciKey(
                label = if (is2nd) "x³" else "x²",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_cube else R.string.cd_key_sq),
                onClick = { viewModel.onPostfixOp(if (is2nd) PostfixOp.CUBE else PostfixOp.SQUARE) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_sq_cube"
            )
            AdvSciKey(
                label = if (is2nd) "ʸ√x" else "xʸ",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_yroot else R.string.cd_key_pow),
                onClick = { viewModel.onOperator(if (is2nd) BinaryOp.YROOT else BinaryOp.POW) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_pow_yroot"
            )
            AdvSciKey(
                label = if (is2nd) "2ˣ" else "eˣ",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_exp2 else R.string.cd_key_exp),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.EXP2 else PrefixFunc.EXP) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_exp_2x"
            )
            AdvSciKey(
                label = if (is2nd) "logᵧ" else "10ˣ",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_log_base else R.string.cd_key_exp10),
                onClick = {
                    if (is2nd) viewModel.onOperator(BinaryOp.LOG_BASE) else viewModel.onPrefixFunction(PrefixFunc.EXP10)
                },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_10x_logbase"
            )
            AdvSciKey("Ans", stringResource(R.string.cd_key_ans), { viewModel.onAns() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ans")

            Spacer(modifier = Modifier.width(3.dp))

            CalcKey("7", "7", CalcKeyType.DIGIT, { viewModel.onDigit('7') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_7")
            CalcKey("8", "8", CalcKeyType.DIGIT, { viewModel.onDigit('8') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_8")
            CalcKey("9", "9", CalcKeyType.DIGIT, { viewModel.onDigit('9') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_9")
            CalcKey("×", stringResource(R.string.cd_key_multiply), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.MUL) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_mul")
        }

        // Row 3: 1/x/|x|, √/∛, ln/log₂, log₁₀, x!, mod | 4 5 6 −
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey(
                label = if (is2nd) "|x|" else "1/x",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_abs else R.string.cd_key_recip),
                onClick = { if (is2nd) viewModel.onPrefixFunction(PrefixFunc.ABS) else viewModel.onReciprocal() },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_recip_abs"
            )
            AdvSciKey(
                label = if (is2nd) "∛" else "√",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_cbrt else R.string.cd_key_sqrt),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.CBRT else PrefixFunc.SQRT) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_sqrt_cbrt"
            )
            AdvSciKey(
                label = if (is2nd) "log₂" else "ln",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_log2 else R.string.cd_key_ln),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.LOG2 else PrefixFunc.LN) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_ln_log2"
            )
            AdvSciKey("log₁₀", stringResource(R.string.cd_key_log), { viewModel.onPrefixFunction(PrefixFunc.LOG) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_log10")
            AdvSciKey("x!", stringResource(R.string.cd_key_fact), { viewModel.onPostfixOp(PostfixOp.FACTORIAL) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_fact")
            AdvSciKey("mod", stringResource(R.string.cd_key_mod), { viewModel.onOperator(BinaryOp.MOD) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mod")

            Spacer(modifier = Modifier.width(3.dp))

            CalcKey("4", "4", CalcKeyType.DIGIT, { viewModel.onDigit('4') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_4")
            CalcKey("5", "5", CalcKeyType.DIGIT, { viewModel.onDigit('5') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_5")
            CalcKey("6", "6", CalcKeyType.DIGIT, { viewModel.onDigit('6') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_6")
            CalcKey("−", stringResource(R.string.cd_key_minus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.SUB) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_sub")
        }

        // Row 4: π, sin/sin⁻¹, cos/cos⁻¹, tan/tan⁻¹, e, EE | 1 2 3 +
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("π", stringResource(R.string.cd_key_pi), { viewModel.onConstant(ConstSymbol.PI) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_pi")
            AdvSciKey(
                label = if (is2nd) "sin⁻¹" else "sin",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_asin else R.string.cd_key_sin),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ASIN else PrefixFunc.SIN) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_sin_asin"
            )
            AdvSciKey(
                label = if (is2nd) "cos⁻¹" else "cos",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_acos else R.string.cd_key_cos),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ACOS else PrefixFunc.COS) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_cos_acos"
            )
            AdvSciKey(
                label = if (is2nd) "tan⁻¹" else "tan",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_atan else R.string.cd_key_tan),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ATAN else PrefixFunc.TAN) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_tan_atan"
            )
            AdvSciKey("e", stringResource(R.string.cd_key_e), { viewModel.onConstant(ConstSymbol.E) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_e")
            AdvSciKey("EE", stringResource(R.string.cd_key_ee), { viewModel.onOperator(BinaryOp.EE) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ee")

            Spacer(modifier = Modifier.width(3.dp))

            CalcKey("1", "1", CalcKeyType.DIGIT, { viewModel.onDigit('1') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_1")
            CalcKey("2", "2", CalcKeyType.DIGIT, { viewModel.onDigit('2') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_2")
            CalcKey("3", "3", CalcKeyType.DIGIT, { viewModel.onDigit('3') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_3")
            CalcKey("+", stringResource(R.string.cd_key_plus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.ADD) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_add")
        }

        // Row 5: Deg/Rad, sinh/sinh⁻¹, cosh/cosh⁻¹, tanh/tanh⁻¹, Rand, nCr/nPr | 0 (2w) . =
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey(angleLabel, stringResource(R.string.cd_key_angle_mode), { viewModel.toggleAngleMode() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_angle_mode")
            AdvSciKey(
                label = if (is2nd) "sinh⁻¹" else "sinh",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_asinh else R.string.cd_key_sinh),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ASINH else PrefixFunc.SINH) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_sinh_asinh"
            )
            AdvSciKey(
                label = if (is2nd) "cosh⁻¹" else "cosh",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_acosh else R.string.cd_key_cosh),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ACOSH else PrefixFunc.COSH) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_cosh_acosh"
            )
            AdvSciKey(
                label = if (is2nd) "tanh⁻¹" else "tanh",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_atanh else R.string.cd_key_tanh),
                onClick = { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ATANH else PrefixFunc.TANH) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_tanh_atanh"
            )
            AdvSciKey("Rand", stringResource(R.string.cd_key_rand), { viewModel.onRandom() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_rand")
            AdvSciKey(
                label = if (is2nd) "nPr" else "nCr",
                contentDesc = stringResource(if (is2nd) R.string.cd_key_npr else R.string.cd_key_ncr),
                onClick = { viewModel.onOperator(if (is2nd) BinaryOp.NPR else BinaryOp.NCR) },
                modifier = Modifier.weight(1f).height(rowHeight),
                hapticsEnabled = hapticsEnabled,
                radius = radius,
                textStyle = sciStyle,
                testTag = "adv_key_ncr_npr"
            )

            Spacer(modifier = Modifier.width(3.dp))

            CalcKey("0", "0", CalcKeyType.DIGIT, { viewModel.onDigit('0') }, Modifier.weight(2.08f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_0")
            CalcKey(".", stringResource(R.string.cd_key_decimal), CalcKeyType.DIGIT, { viewModel.onDecimalPoint() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_dot")
            CalcKey("=", stringResource(R.string.cd_key_equals), CalcKeyType.OPERATOR, { viewModel.onEquals() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = radius, textStyleOverride = digitStyle, testTag = "adv_key_eq")
        }
    }
}

@Composable
private fun PortraitFallbackAdvancedKeypad(
    state: CalculatorUiState,
    rowHeight: Dp,
    gap: Dp,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val is2nd = state.secondFunctionMode
    val angleLabel = if (state.angleMode == AngleMode.DEG) {
        stringResource(R.string.angle_deg)
    } else {
        stringResource(R.string.angle_rad)
    }
    val sciFontSp = (rowHeight.value * 0.29f).coerceIn(11f, 13.5f).sp
    val digitFontSp = (rowHeight.value * 0.42f).coerceIn(15f, 20f).sp
    val sciStyle = CalcTheme.typography.keyLabelFunction.copy(fontSize = sciFontSp, lineHeight = sciFontSp * 1.15f)
    val digitStyle = CalcTheme.typography.keyLabelSmall.copy(fontSize = digitFontSp, lineHeight = digitFontSp * 1.15f)
    val radius = (rowHeight * 0.34f).coerceIn(10.dp, 16.dp)
    val iconSize = (rowHeight * 0.46f).coerceIn(15.dp, 22.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // 5 scientific rows × 6 cols
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("(", stringResource(R.string.cd_key_open_paren), { viewModel.onOpenParen() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_open_paren")
            AdvSciKey(")", stringResource(R.string.cd_key_close_paren), { viewModel.onCloseParen() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_close_paren")
            AdvSciKey("mc", stringResource(R.string.cd_key_mc), { viewModel.onMemoryClear() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mc")
            AdvSciKey("m+", stringResource(R.string.cd_key_mplus), { viewModel.onMemoryAdd() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mplus")
            AdvSciKey("m−", stringResource(R.string.cd_key_mminus), { viewModel.onMemorySubtract() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mminus")
            AdvSciKey("mr", stringResource(R.string.cd_key_mr), { viewModel.onMemoryRecall() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, isActive = state.hasMemory, testTag = "adv_key_mr")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("2ⁿᵈ", stringResource(R.string.cd_key_2nd), { viewModel.toggleSecondFunction() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, isActive = is2nd, testTag = "adv_key_2nd")
            AdvSciKey(if (is2nd) "x³" else "x²", stringResource(if (is2nd) R.string.cd_key_cube else R.string.cd_key_sq), { viewModel.onPostfixOp(if (is2nd) PostfixOp.CUBE else PostfixOp.SQUARE) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_sq_cube")
            AdvSciKey(if (is2nd) "ʸ√x" else "xʸ", stringResource(if (is2nd) R.string.cd_key_yroot else R.string.cd_key_pow), { viewModel.onOperator(if (is2nd) BinaryOp.YROOT else BinaryOp.POW) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_pow_yroot")
            AdvSciKey(if (is2nd) "2ˣ" else "eˣ", stringResource(if (is2nd) R.string.cd_key_exp2 else R.string.cd_key_exp), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.EXP2 else PrefixFunc.EXP) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_exp_2x")
            AdvSciKey(if (is2nd) "logᵧ" else "10ˣ", stringResource(if (is2nd) R.string.cd_key_log_base else R.string.cd_key_exp10), { if (is2nd) viewModel.onOperator(BinaryOp.LOG_BASE) else viewModel.onPrefixFunction(PrefixFunc.EXP10) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_10x_logbase")
            AdvSciKey("Ans", stringResource(R.string.cd_key_ans), { viewModel.onAns() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ans")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey(if (is2nd) "|x|" else "1/x", stringResource(if (is2nd) R.string.cd_key_abs else R.string.cd_key_recip), { if (is2nd) viewModel.onPrefixFunction(PrefixFunc.ABS) else viewModel.onReciprocal() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_recip_abs")
            AdvSciKey(if (is2nd) "∛" else "√", stringResource(if (is2nd) R.string.cd_key_cbrt else R.string.cd_key_sqrt), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.CBRT else PrefixFunc.SQRT) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_sqrt_cbrt")
            AdvSciKey(if (is2nd) "log₂" else "ln", stringResource(if (is2nd) R.string.cd_key_log2 else R.string.cd_key_ln), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.LOG2 else PrefixFunc.LN) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ln_log2")
            AdvSciKey("log₁₀", stringResource(R.string.cd_key_log), { viewModel.onPrefixFunction(PrefixFunc.LOG) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_log10")
            AdvSciKey("x!", stringResource(R.string.cd_key_fact), { viewModel.onPostfixOp(PostfixOp.FACTORIAL) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_fact")
            AdvSciKey("mod", stringResource(R.string.cd_key_mod), { viewModel.onOperator(BinaryOp.MOD) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_mod")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey("π", stringResource(R.string.cd_key_pi), { viewModel.onConstant(ConstSymbol.PI) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_pi")
            AdvSciKey(if (is2nd) "sin⁻¹" else "sin", stringResource(if (is2nd) R.string.cd_key_asin else R.string.cd_key_sin), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ASIN else PrefixFunc.SIN) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_sin_asin")
            AdvSciKey(if (is2nd) "cos⁻¹" else "cos", stringResource(if (is2nd) R.string.cd_key_acos else R.string.cd_key_cos), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ACOS else PrefixFunc.COS) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_cos_acos")
            AdvSciKey(if (is2nd) "tan⁻¹" else "tan", stringResource(if (is2nd) R.string.cd_key_atan else R.string.cd_key_tan), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ATAN else PrefixFunc.TAN) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_tan_atan")
            AdvSciKey("e", stringResource(R.string.cd_key_e), { viewModel.onConstant(ConstSymbol.E) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_e")
            AdvSciKey("EE", stringResource(R.string.cd_key_ee), { viewModel.onOperator(BinaryOp.EE) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ee")
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            AdvSciKey(angleLabel, stringResource(R.string.cd_key_angle_mode), { viewModel.toggleAngleMode() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_angle_mode")
            AdvSciKey(if (is2nd) "sinh⁻¹" else "sinh", stringResource(if (is2nd) R.string.cd_key_asinh else R.string.cd_key_sinh), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ASINH else PrefixFunc.SINH) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_sinh_asinh")
            AdvSciKey(if (is2nd) "cosh⁻¹" else "cosh", stringResource(if (is2nd) R.string.cd_key_acosh else R.string.cd_key_cosh), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ACOSH else PrefixFunc.COSH) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_cosh_acosh")
            AdvSciKey(if (is2nd) "tanh⁻¹" else "tanh", stringResource(if (is2nd) R.string.cd_key_atanh else R.string.cd_key_tanh), { viewModel.onPrefixFunction(if (is2nd) PrefixFunc.ATANH else PrefixFunc.TANH) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_tanh_atanh")
            AdvSciKey("Rand", stringResource(R.string.cd_key_rand), { viewModel.onRandom() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_rand")
            AdvSciKey(if (is2nd) "nPr" else "nCr", stringResource(if (is2nd) R.string.cd_key_npr else R.string.cd_key_ncr), { viewModel.onOperator(if (is2nd) BinaryOp.NPR else BinaryOp.NCR) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled, radius, sciStyle, testTag = "adv_key_ncr_npr")
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Standard 5 rows × 4 cols
        val colors = CalcTheme.colors
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.FUNCTION, { viewModel.onAllClear() }, Modifier.weight(1f).height(rowHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, contentColorOverride = colors.clearBlue, testTag = "adv_key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.FUNCTION, { viewModel.onBackspace() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, iconOverride = Icons.AutoMirrored.Outlined.Backspace, iconSize = iconSize, contentColorOverride = colors.errorText, testTag = "adv_key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.FUNCTION, { viewModel.onPercent() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_percent")
            CalcKey("÷", stringResource(R.string.cd_key_divide), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.DIV) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_div")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", "7", CalcKeyType.DIGIT, { viewModel.onDigit('7') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_7")
            CalcKey("8", "8", CalcKeyType.DIGIT, { viewModel.onDigit('8') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_8")
            CalcKey("9", "9", CalcKeyType.DIGIT, { viewModel.onDigit('9') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_9")
            CalcKey("×", stringResource(R.string.cd_key_multiply), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.MUL) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_mul")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", "4", CalcKeyType.DIGIT, { viewModel.onDigit('4') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_4")
            CalcKey("5", "5", CalcKeyType.DIGIT, { viewModel.onDigit('5') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_5")
            CalcKey("6", "6", CalcKeyType.DIGIT, { viewModel.onDigit('6') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_6")
            CalcKey("−", stringResource(R.string.cd_key_minus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.SUB) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_sub")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", "1", CalcKeyType.DIGIT, { viewModel.onDigit('1') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_1")
            CalcKey("2", "2", CalcKeyType.DIGIT, { viewModel.onDigit('2') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_2")
            CalcKey("3", "3", CalcKeyType.DIGIT, { viewModel.onDigit('3') }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_3")
            CalcKey("+", stringResource(R.string.cd_key_plus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.ADD) }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_add")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("0", "0", CalcKeyType.DIGIT, { viewModel.onDigit('0') }, Modifier.weight(2.08f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_0")
            CalcKey(".", stringResource(R.string.cd_key_decimal), CalcKeyType.DIGIT, { viewModel.onDecimalPoint() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_dot")
            CalcKey("=", stringResource(R.string.cd_key_equals), CalcKeyType.OPERATOR, { viewModel.onEquals() }, Modifier.weight(1f).height(rowHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 22.dp, textStyleOverride = digitStyle, testTag = "adv_key_eq")
        }
    }
}

@Composable
private fun AdvSciKey(
    label: String,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier,
    hapticsEnabled: Boolean,
    radius: Dp,
    textStyle: androidx.compose.ui.text.TextStyle,
    isActive: Boolean = false,
    testTag: String
) {
    CalcKey(
        label = label,
        contentDesc = contentDesc,
        keyType = CalcKeyType.SCIENTIFIC,
        onClick = onClick,
        modifier = modifier,
        hapticsEnabled = hapticsEnabled,
        isActive = isActive,
        cornerRadiusOverride = radius,
        textStyleOverride = textStyle,
        testTag = testTag
    )
}

private fun copyAdvToClipboard(context: Context, text: String): Boolean {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("Calculator Value", text))
    return true
}
