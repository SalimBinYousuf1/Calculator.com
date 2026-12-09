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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyType
import com.example.ui.components.CircularIconButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.sleekPillButton
import com.example.ui.theme.CalcTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 0.dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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

    var actualScrolledHorizontalPx by remember { mutableFloatStateOf(0f) }
    val modeSwipeNestedScroll = remember {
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
            .focusRequester(focusRequester)
            .nestedScroll(modeSwipeNestedScroll)
            .pointerInput(state.mode) {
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
                        val nextMode = if (state.mode == CalculatorMode.BASIC) {
                            CalculatorMode.SCIENTIFIC
                        } else {
                            CalculatorMode.BASIC
                        }
                        viewModel.setMode(nextMode)
                    }
                }
            }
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
        val horizontalPad = when {
            screenWidth < 330.dp -> 12.dp
            screenWidth < 370.dp -> 16.dp
            else -> 20.dp
        }
        val showCopy = state.activeError == null && state.previewError == null &&
            (state.expressionText.isNotEmpty() || state.displayValue != "0" || state.justEvaluated)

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
                        horizontalPad = 0.dp,
                        compactHeight = screenHeight < 480.dp,
                        onSelectMode = { viewModel.setMode(it) }
                    )
                    CalculatorDisplayArea(
                        state = state,
                        showCopyButton = showCopy,
                        horizontalPad = 0.dp,
                        shakeOffsetPx = shakeOffset.value,
                        resultAlpha = resultAlpha.value,
                        onToggleAngleMode = { viewModel.toggleAngleMode() },
                        onCopyDisplay = { copyToClipboard(context, state.displayValue) },
                        modifier = Modifier.weight(1f)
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
                        availableHeight = (screenHeight - 24.dp).coerceAtLeast(180.dp),
                        horizontalPad = 0.dp,
                        viewModel = viewModel
                    )
                }
            }
        } else {
            val compactWindow = screenHeight < 500.dp
            val topBarHeight = if (state.mode == CalculatorMode.BASIC) {
                if (compactWindow) 6.dp else 12.dp
            } else {
                if (compactWindow) 46.dp else 56.dp
            }
            val minDisplayHeight = if (state.mode == CalculatorMode.BASIC) {
                (screenHeight * 0.25f).coerceIn(82.dp, 144.dp)
            } else {
                (screenHeight * 0.19f).coerceIn(68.dp, 120.dp)
            }
            val availableKeypadHeight = (screenHeight - topBarHeight - minDisplayHeight)
                .coerceAtLeast(180.dp)
                .coerceAtMost(screenHeight * if (state.mode == CalculatorMode.BASIC) 0.72f else 0.78f)

            Column(modifier = Modifier.fillMaxSize()) {
                CalculatorTopBar(
                    mode = state.mode,
                    horizontalPad = horizontalPad,
                    compactHeight = compactWindow,
                    onSelectMode = { viewModel.setMode(it) }
                )
                CalculatorDisplayArea(
                    state = state,
                    showCopyButton = showCopy,
                    horizontalPad = horizontalPad,
                    shakeOffsetPx = shakeOffset.value,
                    resultAlpha = resultAlpha.value,
                    onToggleAngleMode = { viewModel.toggleAngleMode() },
                    onCopyDisplay = { copyToClipboard(context, state.displayValue) },
                    modifier = Modifier.weight(1f)
                )
                KeypadContainer(
                    mode = state.mode,
                    angleMode = state.angleMode,
                    hapticsEnabled = settings.haptics,
                    availableHeight = availableKeypadHeight,
                    horizontalPad = horizontalPad,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun CalculatorTopBar(
    mode: CalculatorMode,
    horizontalPad: Dp,
    compactHeight: Boolean,
    onSelectMode: (CalculatorMode) -> Unit
) {
    if (mode == CalculatorMode.BASIC) {
        Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 12.dp))
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compactHeight) 46.dp else 56.dp)
                .padding(horizontal = horizontalPad)
        ) {
            val segmentWidth = (maxWidth - 64.dp).coerceIn(150.dp, 210.dp)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                    modifier = Modifier.width(segmentWidth),
                    testTagPrefix = "calc_mode_segment"
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorDisplayArea(
    state: CalculatorUiState,
    showCopyButton: Boolean,
    horizontalPad: Dp,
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = { if (showCopyButton) onCopyDisplay() }
            )
    ) {
        val availH = maxHeight
        val isShortDisplay = availH < 110.dp
        val bottomPad = when {
            availH < 86.dp -> 4.dp
            availH < 118.dp -> 8.dp
            else -> 14.dp
        }
        val midSpacer = if (isShortDisplay) 2.dp else 6.dp
        val showSecondaryRow = secondaryLine.isNotEmpty() || state.mode == CalculatorMode.SCIENTIFIC

        val baseMainStyle = when {
            mainText.length > 14 -> typography.displayMainTiny
            mainText.length > 9 -> typography.displayMainSmall
            else -> typography.displayMain
        }
        val reservedForHeader = if (showSecondaryRow) {
            if (isShortDisplay) 22.dp else 30.dp
        } else {
            0.dp
        }
        val verticalBudgetForMain = (availH - bottomPad - midSpacer - reservedForHeader - 6.dp).coerceAtLeast(32.dp)
        val maxMainFontSp = (verticalBudgetForMain.value * 0.78f).coerceIn(22f, baseMainStyle.fontSize.value)
        val effectiveMainSp = minOf(baseMainStyle.fontSize.value, maxMainFontSp).sp
        val adaptiveMainStyle = baseMainStyle.copy(
            fontSize = effectiveMainSp,
            lineHeight = (effectiveMainSp.value * 1.10f).sp
        )

        val copyTouchSize = if (isShortDisplay) 40.dp else 48.dp
        val copyPillSize = if (isShortDisplay) 32.dp else 38.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = horizontalPad, end = horizontalPad, bottom = bottomPad)
                .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) },
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            if (showSecondaryRow) {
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
                                .defaultMinSize(minWidth = 44.dp, minHeight = if (isShortDisplay) 30.dp else 40.dp)
                                .clickable(onClick = onToggleAngleMode, role = Role.Button)
                                .testTag("angle_mode_label"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .sleekPillButton(CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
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
                            maxLines = if (isShortDisplay) 1 else 2,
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
                                style = if (isShortDisplay) {
                                    typography.expression.copy(fontSize = 16.sp, lineHeight = 20.sp)
                                } else {
                                    typography.expression
                                },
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
                Spacer(modifier = Modifier.height(midSpacer))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showCopyButton) {
                    Box(
                        modifier = Modifier
                            .size(copyTouchSize)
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
                                .size(copyPillSize)
                                .sleekPillButton(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy),
                                tint = colors.copyButtonIcon,
                                modifier = Modifier.size(if (isShortDisplay) 15.dp else 17.dp)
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
                        style = adaptiveMainStyle,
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
}

@Composable
private fun KeypadContainer(
    mode: CalculatorMode,
    angleMode: AngleMode,
    hapticsEnabled: Boolean,
    availableHeight: Dp,
    horizontalPad: Dp,
    viewModel: CalculatorViewModel
) {
    if (mode == CalculatorMode.BASIC) {
        val gap = when {
            availableHeight < 250.dp -> 6.dp
            availableHeight < 310.dp -> 8.dp
            else -> 12.dp
        }
        val bottomPad = if (availableHeight < 250.dp) 6.dp else 12.dp
        val maxRowHeight = ((availableHeight - bottomPad - gap * 4) / 5f).coerceIn(32.dp, 78.dp)
        BasicKeypad(
            keyHeight = maxRowHeight,
            gap = gap,
            horizontalPad = horizontalPad,
            bottomPad = bottomPad,
            hapticsEnabled = hapticsEnabled,
            viewModel = viewModel
        )
    } else {
        val gap = when {
            availableHeight < 340.dp -> 4.dp
            availableHeight < 460.dp -> 6.dp
            else -> 9.dp
        }
        val bottomPad = if (availableHeight < 340.dp) 4.dp else 10.dp
        val stripHeight = (availableHeight * 0.085f).coerceIn(28.dp, 44.dp)
        val rowHeight = ((availableHeight - stripHeight - bottomPad - gap * 8) / 8f)
            .coerceIn(28.dp, 52.dp)
        ScientificKeypad(
            stripHeight = stripHeight,
            keyHeight = rowHeight,
            gap = gap,
            horizontalPad = horizontalPad,
            bottomPad = bottomPad,
            angleMode = angleMode,
            hapticsEnabled = hapticsEnabled,
            viewModel = viewModel
        )
    }
}

@Composable
private fun BasicKeypad(
    keyHeight: Dp,
    gap: Dp,
    horizontalPad: Dp,
    bottomPad: Dp,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val colors = CalcTheme.colors
    val typography = CalcTheme.typography
    val isCompact = keyHeight < 50.dp
    val digitStyle = if (isCompact) {
        val sp = (keyHeight.value * 0.44f).coerceIn(15f, typography.keyLabel.fontSize.value).sp
        typography.keyLabel.copy(fontSize = sp, lineHeight = sp * 1.1f)
    } else null
    val funcStyle = if (isCompact) {
        val sp = (keyHeight.value * 0.38f).coerceIn(13f, typography.keyLabelSmall.fontSize.value).sp
        typography.keyLabelSmall.copy(fontSize = sp, lineHeight = sp * 1.1f)
    } else null
    val iconSize = if (isCompact) (keyHeight * 0.46f).coerceIn(15.dp, 24.dp) else 24.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .padding(bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.FUNCTION, { viewModel.onAllClear() }, Modifier.weight(1f).height(keyHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, textStyleOverride = funcStyle, contentColorOverride = colors.clearBlue, testTag = "key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.FUNCTION, { viewModel.onBackspace() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, iconOverride = Icons.AutoMirrored.Outlined.Backspace, iconSize = iconSize, contentColorOverride = colors.errorText, testTag = "key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.FUNCTION, { viewModel.onPercent() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = funcStyle, testTag = "key_percent")
            CalcKey("÷", stringResource(R.string.cd_key_divide), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.DIV) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_div")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("7", "7", CalcKeyType.DIGIT, { viewModel.onDigit('7') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_7")
            CalcKey("8", "8", CalcKeyType.DIGIT, { viewModel.onDigit('8') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_8")
            CalcKey("9", "9", CalcKeyType.DIGIT, { viewModel.onDigit('9') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_9")
            CalcKey("×", stringResource(R.string.cd_key_multiply), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.MUL) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_mul")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("4", "4", CalcKeyType.DIGIT, { viewModel.onDigit('4') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_4")
            CalcKey("5", "5", CalcKeyType.DIGIT, { viewModel.onDigit('5') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_5")
            CalcKey("6", "6", CalcKeyType.DIGIT, { viewModel.onDigit('6') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_6")
            CalcKey("−", stringResource(R.string.cd_key_minus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.SUB) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_sub")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("1", "1", CalcKeyType.DIGIT, { viewModel.onDigit('1') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_1")
            CalcKey("2", "2", CalcKeyType.DIGIT, { viewModel.onDigit('2') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_2")
            CalcKey("3", "3", CalcKeyType.DIGIT, { viewModel.onDigit('3') }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_3")
            CalcKey("+", stringResource(R.string.cd_key_plus), CalcKeyType.OPERATOR, { viewModel.onOperator(BinaryOp.ADD) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_add")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("0", "0", CalcKeyType.DIGIT, { viewModel.onDigit('0') }, Modifier.weight(2.08f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_0")
            CalcKey(".", stringResource(R.string.cd_key_decimal), CalcKeyType.DIGIT, { viewModel.onDecimalPoint() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_dot")
            CalcKey("=", stringResource(R.string.cd_key_equals), CalcKeyType.OPERATOR, { viewModel.onEquals() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = digitStyle, testTag = "key_eq")
        }
    }
}

@Composable
private fun ScientificKeypad(
    stripHeight: Dp,
    keyHeight: Dp,
    gap: Dp,
    horizontalPad: Dp,
    bottomPad: Dp,
    angleMode: AngleMode,
    hapticsEnabled: Boolean,
    viewModel: CalculatorViewModel
) {
    val typography = CalcTheme.typography
    val colors = CalcTheme.colors
    val angleLabel = if (angleMode == AngleMode.DEG) stringResource(R.string.angle_deg) else stringResource(R.string.angle_rad)

    val isCompact = keyHeight < 42.dp
    val sciTextStyle = if (isCompact) {
        val sp = (keyHeight.value * 0.36f).coerceIn(11f, typography.keyLabelFunction.fontSize.value).sp
        typography.keyLabelFunction.copy(fontSize = sp, lineHeight = sp * 1.1f)
    } else null
    val sciOpTextStyle = if (isCompact) {
        val sp = (keyHeight.value * 0.42f).coerceIn(13f, typography.keyLabelSmall.fontSize.value).sp
        typography.keyLabelSmall.copy(fontSize = sp, lineHeight = sp * 1.1f)
    } else typography.keyLabelSmall
    val iconSize = if (isCompact) (keyHeight * 0.48f).coerceIn(14.dp, 22.dp) else 22.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
            .padding(bottom = bottomPad),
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
                textStyleOverride = sciTextStyle,
                testTag = "key_parens"
            )
            CalcKey("π", stringResource(R.string.cd_key_pi), CalcKeyType.SCIENTIFIC, { viewModel.onConstant(ConstSymbol.PI) }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, textStyleOverride = sciTextStyle, testTag = "key_pi")
            CalcKey("e", stringResource(R.string.cd_key_e), CalcKeyType.SCIENTIFIC, { viewModel.onConstant(ConstSymbol.E) }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, textStyleOverride = sciTextStyle, testTag = "key_e")
            CalcKey(angleLabel, stringResource(R.string.cd_key_angle_mode), CalcKeyType.SCIENTIFIC, { viewModel.toggleAngleMode() }, Modifier.weight(1f).height(stripHeight), hapticsEnabled = hapticsEnabled, cornerRadiusOverride = 12.dp, textStyleOverride = sciTextStyle, testTag = "key_deg_rad")
        }

        // Row 1: sin, cos, tan, ln
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("sin", stringResource(R.string.cd_key_sin), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.SIN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_sin")
            CalcKey("cos", stringResource(R.string.cd_key_cos), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.COS) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_cos")
            CalcKey("tan", stringResource(R.string.cd_key_tan), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.TAN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_tan")
            CalcKey("ln", stringResource(R.string.cd_key_ln), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.LN) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_ln")
        }

        // Row 2: log, eˣ, x², xʸ
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("log", stringResource(R.string.cd_key_log), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.LOG) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_log")
            CalcKey("eˣ", stringResource(R.string.cd_key_exp), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.EXP) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_exp")
            CalcKey("x²", stringResource(R.string.cd_key_sq), CalcKeyType.SCIENTIFIC, { viewModel.onPostfixOp(PostfixOp.SQUARE) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_sq")
            CalcKey("xʸ", stringResource(R.string.cd_key_pow), CalcKeyType.SCIENTIFIC, { viewModel.onOperator(BinaryOp.POW) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_pow")
        }

        // Row 3: √, ∛, 1/x, n!
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("√", stringResource(R.string.cd_key_sqrt), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.SQRT) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_sqrt")
            CalcKey("∛", stringResource(R.string.cd_key_cbrt), CalcKeyType.SCIENTIFIC, { viewModel.onPrefixFunction(PrefixFunc.CBRT) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_cbrt")
            CalcKey("1/x", stringResource(R.string.cd_key_recip), CalcKeyType.SCIENTIFIC, { viewModel.onReciprocal() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_recip")
            CalcKey("n!", stringResource(R.string.cd_key_fact), CalcKeyType.SCIENTIFIC, { viewModel.onPostfixOp(PostfixOp.FACTORIAL) }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciTextStyle, testTag = "key_fact")
        }

        // Row 4: C, Backspace, %, ÷
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey("C", stringResource(R.string.cd_key_clear), CalcKeyType.SCIENTIFIC, { viewModel.onAllClear() }, Modifier.weight(1f).height(keyHeight), onLongClick = { viewModel.onAllClear() }, hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, contentColorOverride = colors.clearBlue, testTag = "sci_key_c")
            CalcKey("", stringResource(R.string.cd_key_backspace), CalcKeyType.SCIENTIFIC, { viewModel.onBackspace() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, iconOverride = Icons.AutoMirrored.Outlined.Backspace, iconSize = iconSize, contentColorOverride = colors.errorText, testTag = "sci_key_backspace")
            CalcKey("%", stringResource(R.string.cd_key_percent), CalcKeyType.SCIENTIFIC, { viewModel.onPercent() }, Modifier.weight(1f).height(keyHeight), hapticsEnabled = hapticsEnabled, textStyleOverride = sciOpTextStyle, testTag = "sci_key_percent")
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
