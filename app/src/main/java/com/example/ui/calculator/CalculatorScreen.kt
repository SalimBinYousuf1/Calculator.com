package com.example.ui.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.expression.BinaryOp
import com.example.core.expression.ConstSymbol
import com.example.core.expression.PostfixOp
import com.example.core.expression.PrefixFunc
import com.example.core.math.AngleMode
import com.example.core.math.CalcError
import com.example.data.prefs.CalculatorMode
import com.example.data.prefs.UserSettings
import com.example.ui.components.AppSnackbarHost
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyType
import com.example.ui.components.CircularIconButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    settings: UserSettings,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = CalcTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    val reduceMotion = isReduceMotionEnabled()
    val focusRequester = remember { FocusRequester() }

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
                    shakeOffset.animateTo(18f, tween(75))
                    shakeOffset.animateTo(-18f, tween(75))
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .padding(bottom = bottomBarClearance)
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val isSci = state.mode == CalculatorMode.SCIENTIFIC
                when {
                    event.key == Key.Zero && !event.isShiftPressed -> { viewModel.onDigit('0'); true }
                    event.key == Key.One -> { viewModel.onDigit('1'); true }
                    event.key == Key.Two -> { viewModel.onDigit('2'); true }
                    event.key == Key.Three -> { viewModel.onDigit('3'); true }
                    event.key == Key.Four -> { viewModel.onDigit('4'); true }
                    event.key == Key.Five && !event.isShiftPressed -> { viewModel.onDigit('5'); true }
                    event.key == Key.Six -> { viewModel.onDigit('6'); true }
                    event.key == Key.Seven -> { viewModel.onDigit('7'); true }
                    event.key == Key.Eight && !event.isShiftPressed -> { viewModel.onDigit('8'); true }
                    event.key == Key.Nine && !event.isShiftPressed -> { viewModel.onDigit('9'); true }
                    event.key == Key.Period || event.key == Key.NumPadDot -> { viewModel.onDecimalPoint(); true }
                    event.key == Key.Plus || event.key == Key.NumPadAdd || (event.key == Key.Equals && event.isShiftPressed) -> { viewModel.onOperator(BinaryOp.ADD); true }
                    event.key == Key.Minus || event.key == Key.NumPadSubtract -> { viewModel.onOperator(BinaryOp.SUB); true }
                    event.key == Key.Multiply || event.key == Key.NumPadMultiply || (event.key == Key.Eight && event.isShiftPressed) -> { viewModel.onOperator(BinaryOp.MUL); true }
                    event.key == Key.Slash || event.key == Key.NumPadDivide -> { viewModel.onOperator(BinaryOp.DIV); true }
                    event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Equals -> { viewModel.onEquals(); true }
                    event.key == Key.Backspace -> { viewModel.onBackspace(); true }
                    event.key == Key.Escape -> { viewModel.onAllClear(); true }
                    event.key == Key.C && !isSci -> { viewModel.onAllClear(); true }
                    event.key == Key.Nine && event.isShiftPressed -> { viewModel.onOpenParen(); true }
                    event.key == Key.Zero && event.isShiftPressed -> { viewModel.onCloseParen(); true }
                    event.key == Key.Five && event.isShiftPressed -> { viewModel.onPercent(); true }
                    isSci && event.key == Key.P -> { viewModel.onConstant(ConstSymbol.PI); true }
                    isSci && event.key == Key.E -> { viewModel.onConstant(ConstSymbol.E); true }
                    isSci && event.key == Key.S -> { viewModel.onPrefixFunction(PrefixFunc.SIN); true }
                    isSci && event.key == Key.C -> { viewModel.onPrefixFunction(PrefixFunc.COS); true }
                    isSci && event.key == Key.T -> { viewModel.onPrefixFunction(PrefixFunc.TAN); true }
                    isSci && event.key == Key.L -> { viewModel.onPrefixFunction(PrefixFunc.LOG); true }
                    isSci && event.key == Key.R -> { viewModel.onPrefixFunction(PrefixFunc.SQRT); true }
                    else -> false
                }
            }
    ) {
        val screenWidth = this@BoxWithConstraints.maxWidth
        val screenHeight = this@BoxWithConstraints.maxHeight
        val isWideTablet = screenWidth >= 600.dp

        if (isWideTablet) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CalculatorTopBar(
                        mode = state.mode,
                        isDarkTheme = isDarkTheme,
                        onToggleMode = { viewModel.toggleMode() },
                        onSelectMode = { viewModel.setMode(it) },
                        onToggleTheme = onToggleTheme
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    CalculatorDisplayArea(
                        state = state,
                        shakeOffsetPx = shakeOffset.value,
                        resultAlpha = resultAlpha.value,
                        onSwipeDelete = { viewModel.onBackspace() },
                        onToggleAngleMode = { viewModel.toggleAngleMode() },
                        onCopyDisplay = {
                            if (copyToClipboard(context, state.displayValue)) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(context.getString(R.string.copied_toast))
                                }
                            }
                        }
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 520.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    KeypadContainer(
                        mode = state.mode,
                        angleMode = state.angleMode,
                        hapticsEnabled = settings.haptics,
                        availableHeight = screenHeight - 24.dp,
                        viewModel = viewModel
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                CalculatorTopBar(
                    mode = state.mode,
                    isDarkTheme = isDarkTheme,
                    onToggleMode = { viewModel.toggleMode() },
                    onSelectMode = { viewModel.setMode(it) },
                    onToggleTheme = onToggleTheme
                )
                CalculatorDisplayArea(
                    state = state,
                    shakeOffsetPx = shakeOffset.value,
                    resultAlpha = resultAlpha.value,
                    onSwipeDelete = { viewModel.onBackspace() },
                    onToggleAngleMode = { viewModel.toggleAngleMode() },
                    onCopyDisplay = {
                        if (copyToClipboard(context, state.displayValue)) {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(context.getString(R.string.copied_toast))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                KeypadContainer(
                    mode = state.mode,
                    angleMode = state.angleMode,
                    hapticsEnabled = settings.haptics,
                    availableHeight = (screenHeight - bottomBarClearance - 170.dp)
                        .coerceAtMost((screenHeight - bottomBarClearance) * 0.66f),
                    viewModel = viewModel
                )
            }
        }

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
private fun CalculatorTopBar(
    mode: CalculatorMode,
    isDarkTheme: Boolean,
    onToggleMode: () -> Unit,
    onSelectMode: (CalculatorMode) -> Unit,
    onToggleTheme: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (mode == CalculatorMode.BASIC) {
            Spacer(modifier = Modifier.width(44.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularIconButton(
                    icon = Icons.Outlined.Functions,
                    contentDescription = stringResource(R.string.cd_scientific_toggle),
                    onClick = onToggleMode,
                    testTag = "scientific_toggle_button"
                )
                CircularIconButton(
                    icon = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(
                        if (isDarkTheme) R.string.cd_toggle_light_mode else R.string.cd_toggle_dark_mode
                    ),
                    onClick = onToggleTheme,
                    testTag = "theme_toggle_button"
                )
            }
        } else {
            CircularIconButton(
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = { onSelectMode(CalculatorMode.BASIC) },
                testTag = "back_to_basic_button"
            )
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.mode_basic),
                    stringResource(R.string.mode_scientific)
                ),
                selectedIndex = 1,
                onSelect = { idx ->
                    onSelectMode(if (idx == 0) CalculatorMode.BASIC else CalculatorMode.SCIENTIFIC)
                },
                modifier = Modifier.width(210.dp),
                testTagPrefix = "calc_mode_segment"
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorDisplayArea(
    state: CalculatorUiState,
    shakeOffsetPx: Float,
    resultAlpha: Float,
    onSwipeDelete: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onCopyDisplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CalcTheme.colors
    val typography = CalcTheme.typography
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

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

    val mainText = when (state.activeError) {
        CalcError.Overflow -> stringResource(R.string.error_overflow)
        null -> state.displayValue
        else -> stringResource(R.string.error_title)
    }

    val secondaryLine = when {
        errorReason != null -> errorReason
        state.underflowNotice -> stringResource(R.string.error_reason_underflow)
        state.historyMismatchNotice -> stringResource(R.string.history_different_settings)
        else -> state.expressionText
    }

    val mainStyle = when {
        mainText.length > 14 -> typography.displayMainTiny
        mainText.length > 9 -> typography.displayMainSmall
        else -> typography.displayMain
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (abs(dragAccumulated) > 48f) {
                            onSwipeDelete()
                        }
                        dragAccumulated = 0f
                    }
                )
            }
            .combinedClickable(
                onClick = {},
                onLongClick = onCopyDisplay
            )
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) },
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.mode == CalculatorMode.SCIENTIFIC) {
                val angleLabel = if (state.angleMode == AngleMode.DEG) {
                    stringResource(R.string.angle_deg)
                } else {
                    stringResource(R.string.angle_rad)
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onToggleAngleMode, role = Role.Button)
                        .testTag("angle_mode_label"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .sleekPillButton(CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = angleLabel,
                            style = typography.caption,
                            color = colors.textPrimary
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (errorReason != null || state.historyMismatchNotice) {
                Text(
                    text = secondaryLine,
                    style = if (state.historyMismatchNotice) typography.caption else typography.expression,
                    color = if (errorReason != null) colors.errorText else colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .testTag("calculator_expression_text")
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .horizontalScroll(exprScrollState),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = secondaryLine,
                        style = typography.expression,
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("calculator_expression_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.activeError == null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            onClick = onCopyDisplay,
                            role = Role.Button
                        )
                        .testTag("copy_result_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .sleekPillButton(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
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
                    style = mainStyle,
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
                        .testTag("calculator_display_text")
                )
            }
        }
    }
}

@Composable
private fun KeypadContainer(
    mode: CalculatorMode,
    angleMode: AngleMode,
    hapticsEnabled: Boolean,
    availableHeight: Dp,
    viewModel: CalculatorViewModel
) {
    if (mode == CalculatorMode.BASIC) {
        val gap = 12.dp
        val maxRowHeight = ((availableHeight - 12.dp - gap * 4) / 5f).coerceIn(52.dp, 78.dp)
        BasicKeypad(
            keyHeight = maxRowHeight,
            hapticsEnabled = hapticsEnabled,
            viewModel = viewModel
        )
    } else {
        val gap = if (availableHeight < 500.dp) 6.dp else 10.dp
        val stripHeight = if (availableHeight < 460.dp) 38.dp else 44.dp
        val minKeyHeight = if (availableHeight < 460.dp) 38.dp else 48.dp
        val rowHeight = ((availableHeight - stripHeight - 10.dp - gap * 8) / 8f)
            .coerceIn(minKeyHeight, 52.dp)
        ScientificKeypad(
            stripHeight = stripHeight,
            keyHeight = rowHeight,
            gap = gap,
            angleMode = angleMode,
            hapticsEnabled = hapticsEnabled,
            viewModel = viewModel
        )
    }
}

@Composable
private fun BasicKeypad(
    keyHeight: Dp,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val colors = CalcTheme.colors
    val gap = 12.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.FUNCTION, { viewModel.onAllClear() }, Modifier.weight(1f).height(keyHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, contentColorOverride = colors.clearBlue, testTag = "key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.FUNCTION, { viewModel.onBackspace() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, iconOverride = Icons.AutoMirrored.Outlined.Backspace, contentColorOverride = colors.errorText, testTag = "key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.FUNCTION, { viewModel.onPercent() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_percent")
            CalcKey("÷", stringResource(R.string.cd_key_divide), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.DIV) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_div")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", "7", CalcKeyType.DIGIT, { viewModel.onDigit('7') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_7")
            CalcKey("8", "8", CalcKeyType.DIGIT, { viewModel.onDigit('8') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_8")
            CalcKey("9", "9", CalcKeyType.DIGIT, { viewModel.onDigit('9') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_9")
            CalcKey("×", stringResource(R.string.cd_key_multiply), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.MUL) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_mul")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", "4", CalcKeyType.DIGIT, { viewModel.onDigit('4') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_4")
            CalcKey("5", "5", CalcKeyType.DIGIT, { viewModel.onDigit('5') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_5")
            CalcKey("6", "6", CalcKeyType.DIGIT, { viewModel.onDigit('6') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_6")
            CalcKey("−", stringResource(R.string.cd_key_minus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.SUB) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_sub")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", "1", CalcKeyType.DIGIT, { viewModel.onDigit('1') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_1")
            CalcKey("2", "2", CalcKeyType.DIGIT, { viewModel.onDigit('2') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_2")
            CalcKey("3", "3", CalcKeyType.DIGIT, { viewModel.onDigit('3') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_3")
            CalcKey("+", stringResource(R.string.cd_key_plus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.ADD) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_add")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("0", "0", CalcKeyType.DIGIT, { viewModel.onDigit('0') }, Modifier.weight(2.08f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_0")
            CalcKey(".", stringResource(R.string.cd_key_decimal), CalcKeyType.DIGIT, { viewModel.onDecimalPoint() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_dot")
            CalcKey("=", stringResource(R.string.cd_key_equals), CalcKeyType.OPERATOR, { viewModel.onEquals() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_eq")
        }
    }
}

@Composable
private fun ScientificKeypad(
    stripHeight: Dp,
    keyHeight: Dp,
    gap: Dp,
    angleMode: AngleMode,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val angleLabel = if (angleMode == AngleMode.DEG) stringResource(R.string.angle_deg) else stringResource(R.string.angle_rad)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // D3 Strip: ( ), π, e, DEG/RAD
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                label = "( )",
                contentDesc = stringResource(R.string.cd_key_parens),
                keyType = CalcKeyType.SCIENTIFIC,
                onClick = { viewModel.onSmartParen() },
                onLongClick = { viewModel.onCloseParen() },
                modifier = Modifier.weight(1f).height(stripHeight),
                hapticsEnabled = hapticsEnabled,
                cornerRadiusOverride = 12.dp,
                testTag = "key_parens"
            )
            CalcKey("π", stringResource(R.string.cd_key_pi), CalcKeyType.SCIENTIFIC, { viewModel.onConstant(ConstSymbol.PI) }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, testTag = "key_pi")
            CalcKey("e", stringResource(R.string.cd_key_e), CalcKeyType.SCIENTIFIC, { viewModel.onConstant(ConstSymbol.E) }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, testTag = "key_e")
            CalcKey(angleLabel, stringResource(R.string.cd_key_angle_mode), CalcKeyType.SCIENTIFIC, { viewModel.toggleAngleMode() }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, testTag = "key_deg_rad")
        }

        // Row 1: sin, cos, tan, ln
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("sin", stringResource(R.string.cd_key_sin), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.SIN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_sin")
            CalcKey("cos", stringResource(R.string.cd_key_cos), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.COS) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_cos")
            CalcKey("tan", stringResource(R.string.cd_key_tan), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.TAN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_tan")
            CalcKey("ln", stringResource(R.string.cd_key_ln), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.LN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_ln")
        }

        // Row 2: log, eˣ, x², xʸ
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("log", stringResource(R.string.cd_key_log), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.LOG) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_log")
            CalcKey("eˣ", stringResource(R.string.cd_key_exp), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.EXP) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_exp")
            CalcKey("x²", stringResource(R.string.cd_key_sq), CalcKeyType.SCIENTIFIC, { viewModel.onPostfixOp(PostfixOp.SQUARE) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_sq")
            CalcKey("xʸ", stringResource(R.string.cd_key_pow), CalcKeyType.SCIENTIFIC, { viewModel.onOperator(BinaryOp.POW) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_pow")
        }

        // Row 3: √, ∛, 1/x, n!
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("√", stringResource(R.string.cd_key_sqrt), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.SQRT) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_sqrt")
            CalcKey("∛", stringResource(R.string.cd_key_cbrt), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.CBRT) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_cbrt")
            CalcKey("1/x", stringResource(R.string.cd_key_recip), CalcKeyType.SCIENTIFIC, { viewModel.onReciprocal() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_recip")
            CalcKey("n!", stringResource(R.string.cd_key_fact), CalcKeyType.SCIENTIFIC, { viewModel.onPostfixOp(PostfixOp.FACTORIAL) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "key_fact")
        }

        // Row 4: C, Backspace, %, ÷
        val colors = CalcTheme.colors
        val sciOpTextStyle = CalcTheme.typography.keyLabelSmall
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.SCIENTIFIC, { viewModel.onAllClear() }, Modifier.weight(1f).height(keyHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, contentColorOverride = colors.clearBlue, testTag = "sci_key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.SCIENTIFIC, { viewModel.onBackspace() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, iconOverride = Icons.AutoMirrored.Outlined.Backspace, contentColorOverride = colors.errorText, testTag = "sci_key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.SCIENTIFIC, { viewModel.onPercent() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, testTag = "sci_key_percent")
            CalcKey("÷", stringResource(R.string.cd_key_divide), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.DIV) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_div")
        }

        // Rows 5-8: Digits & Operators
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", "7", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('7') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_7")
            CalcKey("8", "8", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('8') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_8")
            CalcKey("9", "9", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('9') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_9")
            CalcKey("×", stringResource(R.string.cd_key_multiply), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.MUL) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_mul")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", "4", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('4') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_4")
            CalcKey("5", "5", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('5') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_5")
            CalcKey("6", "6", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('6') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_6")
            CalcKey("−", stringResource(R.string.cd_key_minus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.SUB) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_sub")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", "1", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('1') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_1")
            CalcKey("2", "2", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('2') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_2")
            CalcKey("3", "3", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('3') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_3")
            CalcKey("+", stringResource(R.string.cd_key_plus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.ADD) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_add")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("0", "0", CalcKeyType.SCIENTIFIC, { viewModel.onDigit('0') }, Modifier.weight(2.08f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_0")
            CalcKey(".", stringResource(R.string.cd_key_decimal), CalcKeyType.SCIENTIFIC, { viewModel.onDecimalPoint() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_dot")
            CalcKey("=", stringResource(R.string.cd_key_equals), CalcKeyType.OPERATOR, { viewModel.onEquals() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_eq")
        }
    }
}

private fun copyToClipboard(context: Context, text: String): Boolean {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("Calculator Value", text))
    return true
}
