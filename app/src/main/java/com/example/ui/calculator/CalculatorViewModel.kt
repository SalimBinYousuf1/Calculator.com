package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.expression.BinaryOp
import com.example.core.expression.CalcToken
import com.example.core.expression.ConstSymbol
import com.example.core.expression.ExpressionEvaluator
import com.example.core.expression.PostfixOp
import com.example.core.expression.PrefixFunc
import com.example.core.format.NumberFormatter
import com.example.core.math.AngleMode
import com.example.core.math.CalcError
import com.example.core.math.CalcException
import com.example.core.math.stripTrailingZerosPreserveZero
import com.example.data.prefs.CalculatorMode
import com.example.data.prefs.SettingsStore
import com.example.data.prefs.UserSettings
import com.example.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Locale

data class CalculatorUiState(
    val mode: CalculatorMode = CalculatorMode.BASIC,
    val angleMode: AngleMode = AngleMode.DEG,
    val secondFunctionMode: Boolean = false,
    val hasMemory: Boolean = false,
    val memoryDisplayValue: String? = null,
    val displayValue: String = "0",
    val expressionText: String = "",
    val activeError: CalcError? = null,
    val previewError: CalcError? = null,
    val underflowNotice: Boolean = false,
    val historyMismatchNotice: Boolean = false,
    val errorTriggerCount: Int = 0,
    val resultFadeTrigger: Int = 0,
    val justEvaluated: Boolean = false
)

class CalculatorViewModel(
    private val settingsStore: SettingsStore,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private var currentSettings: UserSettings = UserSettings()
    private val tokens = mutableListOf<CalcToken>()
    private var currentNumber: String = ""
    private var lastResult: BigDecimal? = null
    private var lastRepeatOp: BinaryOp? = null
    private var lastRepeatOperand: BigDecimal? = null
    private var lastRepeatPrefix: PrefixFunc? = null
    private var lastRepeatPostfix: PostfixOp? = null
    private var lastClearTapTimeMs: Long = 0L
    private var loadedStoredResult: BigDecimal? = null
    private var memoryValue: BigDecimal? = null

    init {
        viewModelScope.launch {
            val initial = settingsStore.settings.first()
            currentSettings = initial
            val initialMode = if (initial.keepMode) initial.lastMode else CalculatorMode.BASIC
            _uiState.update {
                it.copy(
                    mode = initialMode,
                    angleMode = initial.angleMode
                )
            }
            settingsStore.settings.collect { settings ->
                currentSettings = settings
                _uiState.update { it.copy(angleMode = settings.angleMode) }
                refreshDisplay(triggerFade = false)
            }
        }
    }

    fun setMode(mode: CalculatorMode) {
        _uiState.update { it.copy(mode = mode) }
        viewModelScope.launch {
            settingsStore.setLastMode(mode)
        }
    }

    fun toggleMode() {
        val next = if (_uiState.value.mode == CalculatorMode.BASIC) {
            CalculatorMode.SCIENTIFIC
        } else {
            CalculatorMode.BASIC
        }
        setMode(next)
    }

    fun toggleAngleMode() {
        val next = if (_uiState.value.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        _uiState.update { it.copy(angleMode = next) }
        refreshDisplay(triggerFade = false)
        viewModelScope.launch {
            settingsStore.setAngleMode(next)
        }
    }

    fun toggleSecondFunction() {
        _uiState.update { it.copy(secondFunctionMode = !it.secondFunctionMode) }
    }

    fun onRandom() {
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        flushCurrentNumber()
        val rawRand = kotlin.random.Random.nextDouble(0.0, 1.0)
        val formattedRand = BigDecimal.valueOf(rawRand)
            .setScale(10, java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
        tokens.add(CalcToken.Number(formattedRand))
        refreshDisplay(triggerFade = false)
    }

    fun onMemoryClear() {
        memoryValue = null
        _uiState.update { it.copy(hasMemory = false, memoryDisplayValue = null) }
    }

    fun onMemoryAdd() {
        val current = currentEvaluatedValueOrNull() ?: return
        val updated = (memoryValue ?: BigDecimal.ZERO).add(current, com.example.core.math.BigDecimalMath.MC_34)
        updateMemory(updated)
    }

    fun onMemorySubtract() {
        val current = currentEvaluatedValueOrNull() ?: return
        val updated = (memoryValue ?: BigDecimal.ZERO).subtract(current, com.example.core.math.BigDecimalMath.MC_34)
        updateMemory(updated)
    }

    fun onMemoryRecall() {
        val mem = memoryValue ?: BigDecimal.ZERO
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        flushCurrentNumber()
        val rawMem = mem.toCompactLiteral()
        if (mem.signum() < 0) {
            tokens.add(CalcToken.UnaryMinus)
            tokens.add(CalcToken.Number(rawMem.removePrefix("-")))
        } else {
            tokens.add(CalcToken.Number(rawMem))
        }
        refreshDisplay(triggerFade = false)
    }

    fun onAns() {
        val ans = lastResult ?: BigDecimal.ZERO
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        flushCurrentNumber()
        val rawAns = ans.toCompactLiteral()
        if (ans.signum() < 0) {
            tokens.add(CalcToken.UnaryMinus)
            tokens.add(CalcToken.Number(rawAns.removePrefix("-")))
        } else {
            tokens.add(CalcToken.Number(rawAns))
        }
        refreshDisplay(triggerFade = false)
    }

    private fun updateMemory(value: BigDecimal) {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value.stripTrailingZeros()
        memoryValue = normalized
        val formatted = NumberFormatter.formatResult(
            value = normalized,
            precision = currentSettings.precision,
            digitGrouping = currentSettings.digitGrouping
        )
        _uiState.update {
            it.copy(
                hasMemory = normalized.compareTo(BigDecimal.ZERO) != 0,
                memoryDisplayValue = if (normalized.compareTo(BigDecimal.ZERO) != 0) formatted else null
            )
        }
    }

    private fun currentEvaluatedValueOrNull(): BigDecimal? {
        if (_uiState.value.activeError != null) return null
        if (_uiState.value.justEvaluated && lastResult != null) return lastResult
        val previewTokens = tokens.toMutableList()
        if (currentNumber.isNotEmpty() && currentNumber != "-") {
            val cleaned = if (currentNumber.endsWith(".")) currentNumber.dropLast(1).ifEmpty { "0" } else currentNumber
            previewTokens.add(CalcToken.Number(cleaned))
        }
        if (previewTokens.isEmpty()) return BigDecimal.ZERO
        val sanitized = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            previewTokens.map { tok ->
                if (tok is CalcToken.Number && tok.raw.endsWith(".")) {
                    CalcToken.Number(tok.raw.dropLast(1).ifEmpty { "0" })
                } else {
                    tok
                }
            }
        )
        if (sanitized.isEmpty()) return null
        return try {
            ExpressionEvaluator.evaluate(sanitized, _uiState.value.angleMode).value
        } catch (_: CalcException) {
            null
        }
    }

    fun onDigit(digit: Char) {
        if (digit !in '0'..'9') return
        if (_uiState.value.activeError != null) {
            clearAllInternal()
        }
        if (_uiState.value.justEvaluated) {
            clearAllInternal()
        }
        if (currentNumber == "0") {
            currentNumber = digit.toString()
        } else if (currentNumber == "-0") {
            currentNumber = "-$digit"
        } else {
            if (significantDigitCount(currentNumber) >= 16) return
            currentNumber += digit
        }
        refreshDisplay(triggerFade = false)
    }

    fun onDecimalPoint() {
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        if (currentNumber.contains('.')) return
        currentNumber = when {
            currentNumber.isEmpty() -> "0."
            currentNumber == "-" -> "-0."
            else -> "$currentNumber."
        }
        refreshDisplay(triggerFade = false)
    }

    fun onToggleSign() {
        if (_uiState.value.activeError != null) return
        if (_uiState.value.justEvaluated && lastResult != null) {
            val negated = lastResult!!.negate()
            lastResult = negated
            tokens.clear()
            currentNumber = negated.toCompactLiteral()
            _uiState.update { it.copy(justEvaluated = false) }
            refreshDisplay(triggerFade = false)
            return
        }
        if (currentNumber.isNotEmpty()) {
            currentNumber = if (currentNumber.startsWith("-")) {
                currentNumber.removePrefix("-")
            } else {
                "-$currentNumber"
            }
        } else {
            val last = tokens.lastOrNull()
            when {
                last is CalcToken.UnaryMinus -> tokens.removeAt(tokens.lastIndex)
                last is CalcToken.Constant -> {
                    val prevIdx = tokens.lastIndex - 1
                    if (prevIdx >= 0 && tokens[prevIdx] is CalcToken.UnaryMinus) {
                        tokens.removeAt(prevIdx)
                    } else {
                        tokens.add(tokens.lastIndex, CalcToken.UnaryMinus)
                    }
                }
                last is CalcToken.CloseParen -> {
                    val openIdx = findMatchingOpenParen(tokens, tokens.lastIndex)
                    if (openIdx >= 0) {
                        if (openIdx - 1 >= 0 && tokens[openIdx - 1] is CalcToken.UnaryMinus) {
                            tokens.removeAt(openIdx - 1)
                        } else {
                            tokens.add(openIdx, CalcToken.UnaryMinus)
                        }
                    }
                }
                last == null || last is CalcToken.Operator || last is CalcToken.OpenParen -> {
                    currentNumber = "-0"
                }
                last is CalcToken.Prefix -> {
                    tokens.add(CalcToken.UnaryMinus)
                }
            }
        }
        refreshDisplay(triggerFade = false)
    }

    fun onPercent() {
        if (_uiState.value.activeError != null) return
        if (_uiState.value.justEvaluated && lastResult != null) {
            tokens.clear()
            tokens.add(CalcToken.Number(lastResult!!.toCompactLiteral()))
            tokens.add(CalcToken.Postfix(PostfixOp.PERCENT))
            _uiState.update { it.copy(justEvaluated = false) }
            evaluateCurrentTokens()
            return
        }
        flushCurrentNumber()
        val last = tokens.lastOrNull()
        if (last is CalcToken.Number || last is CalcToken.Constant || last is CalcToken.CloseParen || last is CalcToken.Postfix) {
            tokens.add(CalcToken.Postfix(PostfixOp.PERCENT))
            refreshDisplay(triggerFade = false)
        }
    }

    fun onBackspace() {
        if (_uiState.value.activeError != null) {
            _uiState.update { it.copy(activeError = null, underflowNotice = false) }
        }
        if (_uiState.value.justEvaluated) {
            _uiState.update { it.copy(justEvaluated = false) }
        }
        if (currentNumber.isNotEmpty()) {
            currentNumber = currentNumber.dropLast(1)
            if (currentNumber == "-") currentNumber = ""
        } else if (tokens.isNotEmpty()) {
            val popped = tokens.removeAt(tokens.lastIndex)
            if (popped is CalcToken.Number && popped.raw.length > 1) {
                currentNumber = popped.raw.dropLast(1)
                if (currentNumber == "-") currentNumber = ""
            } else {
                val tail = tokens.lastOrNull()
                if (tail is CalcToken.Number) {
                    tokens.removeAt(tokens.lastIndex)
                    currentNumber = tail.raw
                }
            }
        }
        refreshDisplay(triggerFade = false)
    }

    fun onClear() {
        val now = System.currentTimeMillis()
        if (_uiState.value.activeError != null) {
            clearAllInternal()
            refreshDisplay(triggerFade = false)
            return
        }
        if (now - lastClearTapTimeMs <= 1000L) {
            lastClearTapTimeMs = 0L
            clearAllInternal()
            refreshDisplay(triggerFade = false)
            return
        }
        lastClearTapTimeMs = now

        if (_uiState.value.justEvaluated) {
            clearAllInternal()
            refreshDisplay(triggerFade = false)
            return
        }

        if (currentNumber.isNotEmpty()) {
            currentNumber = ""
            refreshDisplay(triggerFade = false)
        } else {
            clearAllInternal()
            refreshDisplay(triggerFade = false)
        }
    }

    fun onAllClear() {
        clearAllInternal()
        refreshDisplay(triggerFade = false)
    }

    fun onOperator(op: BinaryOp) {
        if (_uiState.value.activeError != null) {
            if (lastResult != null) {
                val prev = lastResult!!
                clearAllInternal()
                tokens.add(CalcToken.Number(prev.toCompactLiteral()))
                tokens.add(CalcToken.Operator(op))
                refreshDisplay(triggerFade = false)
            }
            return
        }
        if (_uiState.value.justEvaluated && lastResult != null) {
            val prev = lastResult!!
            tokens.clear()
            tokens.add(CalcToken.Number(prev.toCompactLiteral()))
            tokens.add(CalcToken.Operator(op))
            currentNumber = ""
            _uiState.update { it.copy(justEvaluated = false, historyMismatchNotice = false) }
            refreshDisplay(triggerFade = false)
            return
        }
        flushCurrentNumber()
        val last = tokens.lastOrNull()
        when {
            last == null -> {
                if (op == BinaryOp.SUB) {
                    tokens.add(CalcToken.UnaryMinus)
                } else {
                    tokens.add(CalcToken.Number("0"))
                    tokens.add(CalcToken.Operator(op))
                }
            }
            last is CalcToken.Prefix -> {
                // Allow negative argument after prefix function (e.g. sin −30), ignore other binary ops
                if (op == BinaryOp.SUB) {
                    tokens.add(CalcToken.UnaryMinus)
                } else {
                    return
                }
            }
            last is CalcToken.Operator -> {
                tokens[tokens.lastIndex] = CalcToken.Operator(op)
            }
            last is CalcToken.OpenParen -> {
                if (op == BinaryOp.SUB) {
                    tokens.add(CalcToken.UnaryMinus)
                }
            }
            last is CalcToken.UnaryMinus -> {
                if (op != BinaryOp.SUB) {
                    // Replace standalone unary minus at start if user switches to +/×/÷, or ignore after OpenParen/Prefix
                    val prev = tokens.getOrNull(tokens.lastIndex - 1)
                    if (prev == null) {
                        tokens[tokens.lastIndex] = CalcToken.Number("0")
                        tokens.add(CalcToken.Operator(op))
                    } else if (prev is CalcToken.Operator) {
                        tokens.removeAt(tokens.lastIndex)
                        tokens[tokens.lastIndex] = CalcToken.Operator(op)
                    } else {
                        return
                    }
                }
            }
            else -> {
                tokens.add(CalcToken.Operator(op))
            }
        }
        refreshDisplay(triggerFade = false)
    }

    fun onPrefixFunction(fn: PrefixFunc) {
        if (_uiState.value.activeError != null) {
            clearAllInternal()
        }
        if (_uiState.value.justEvaluated && lastResult != null) {
            val prev = lastResult!!
            tokens.clear()
            tokens.add(CalcToken.Prefix(fn))
            tokens.add(CalcToken.OpenParen)
            tokens.add(CalcToken.Number(prev.toCompactLiteral()))
            tokens.add(CalcToken.CloseParen)
            currentNumber = ""
            _uiState.update { it.copy(justEvaluated = false) }
            evaluateCurrentTokens()
            return
        }
        flushCurrentNumber()
        tokens.add(CalcToken.Prefix(fn))
        refreshDisplay(triggerFade = false)
    }

    fun onPostfixOp(op: PostfixOp) {
        if (_uiState.value.activeError != null) return
        if (_uiState.value.justEvaluated && lastResult != null) {
            val prev = lastResult!!
            tokens.clear()
            tokens.add(CalcToken.Number(prev.toCompactLiteral()))
            tokens.add(CalcToken.Postfix(op))
            currentNumber = ""
            _uiState.update { it.copy(justEvaluated = false) }
            evaluateCurrentTokens()
            return
        }
        flushCurrentNumber()
        val last = tokens.lastOrNull()
        if (last is CalcToken.Number || last is CalcToken.Constant || last is CalcToken.CloseParen || last is CalcToken.Postfix) {
            tokens.add(CalcToken.Postfix(op))
            refreshDisplay(triggerFade = false)
        }
    }

    fun onReciprocal() {
        if (_uiState.value.activeError != null) return
        if (_uiState.value.justEvaluated && lastResult != null) {
            val prev = lastResult!!
            tokens.clear()
            tokens.add(CalcToken.Number("1"))
            tokens.add(CalcToken.Operator(BinaryOp.DIV))
            tokens.add(CalcToken.OpenParen)
            tokens.add(CalcToken.Number(prev.toCompactLiteral()))
            tokens.add(CalcToken.CloseParen)
            currentNumber = ""
            _uiState.update { it.copy(justEvaluated = false) }
            evaluateCurrentTokens()
            return
        }
        if (currentNumber.isNotEmpty() && currentNumber != "-") {
            val num = if (currentNumber.endsWith(".")) currentNumber.dropLast(1).ifEmpty { "0" } else currentNumber
            currentNumber = ""
            tokens.add(CalcToken.Number("1"))
            tokens.add(CalcToken.Operator(BinaryOp.DIV))
            tokens.add(CalcToken.Number(num))
            refreshDisplay(triggerFade = false)
        } else {
            flushCurrentNumber()
            val last = tokens.lastOrNull()
            when (last) {
                is CalcToken.Constant -> {
                    tokens.add(tokens.lastIndex, CalcToken.Number("1"))
                    tokens.add(tokens.lastIndex, CalcToken.Operator(BinaryOp.DIV))
                }
                is CalcToken.CloseParen -> {
                    val openIdx = findMatchingOpenParen(tokens, tokens.lastIndex)
                    if (openIdx >= 0) {
                        tokens.add(openIdx, CalcToken.Number("1"))
                        tokens.add(openIdx + 1, CalcToken.Operator(BinaryOp.DIV))
                    } else {
                        tokens.add(CalcToken.Number("1"))
                        tokens.add(CalcToken.Operator(BinaryOp.DIV))
                    }
                }
                else -> {
                    tokens.add(CalcToken.Number("1"))
                    tokens.add(CalcToken.Operator(BinaryOp.DIV))
                }
            }
            refreshDisplay(triggerFade = false)
        }
    }

    fun onConstant(symbol: ConstSymbol) {
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        flushCurrentNumber()
        tokens.add(CalcToken.Constant(symbol))
        refreshDisplay(triggerFade = false)
    }

    fun onSmartParen() {
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
            tokens.add(CalcToken.OpenParen)
            refreshDisplay(triggerFade = false)
            return
        }
        if (canCloseParen()) {
            onCloseParen()
        } else {
            onOpenParen()
        }
    }

    fun onOpenParen() {
        if (_uiState.value.activeError != null || _uiState.value.justEvaluated) {
            clearAllInternal()
        }
        flushCurrentNumber()
        tokens.add(CalcToken.OpenParen)
        refreshDisplay(triggerFade = false)
    }

    fun onCloseParen() {
        if (_uiState.value.activeError != null) return
        if (_uiState.value.justEvaluated) return
        if (!canCloseParen()) return
        flushCurrentNumber()
        tokens.add(CalcToken.CloseParen)
        refreshDisplay(triggerFade = false)
    }

    fun onEquals() {
        if (_uiState.value.activeError != null) return

        // Spec 4.3: Repeat last operator/operand or function when pressing = again
        if (_uiState.value.justEvaluated && lastResult != null) {
            val prev = lastResult!!
            when {
                lastRepeatOp != null && lastRepeatOperand != null -> {
                    tokens.clear()
                    tokens.add(CalcToken.Number(prev.toCompactLiteral()))
                    tokens.add(CalcToken.Operator(lastRepeatOp!!))
                    tokens.add(CalcToken.Number(lastRepeatOperand!!.toCompactLiteral()))
                    evaluateCurrentTokens()
                    return
                }
                lastRepeatPrefix != null -> {
                    tokens.clear()
                    tokens.add(CalcToken.Prefix(lastRepeatPrefix!!))
                    tokens.add(CalcToken.OpenParen)
                    tokens.add(CalcToken.Number(prev.toCompactLiteral()))
                    tokens.add(CalcToken.CloseParen)
                    evaluateCurrentTokens()
                    return
                }
                lastRepeatPostfix != null -> {
                    tokens.clear()
                    tokens.add(CalcToken.Number(prev.toCompactLiteral()))
                    tokens.add(CalcToken.Postfix(lastRepeatPostfix!!))
                    evaluateCurrentTokens()
                    return
                }
            }
            return
        }

        flushCurrentNumber()
        if (tokens.isEmpty()) return
        val sanitized = ExpressionEvaluator.sanitizeForGracefulEvaluation(tokens)
        if (sanitized.isEmpty()) return
        tokens.clear()
        tokens.addAll(sanitized)
        evaluateCurrentTokens()
    }

    fun loadFromHistory(expression: String, storedResult: String, storedAngleMode: String) {
        clearAllInternal()
        val parsed = ExpressionEvaluator.tokenizeString(expression)
        tokens.addAll(parsed)
        val exprText = expression
        val evalAngle = _uiState.value.angleMode
        try {
            val output = ExpressionEvaluator.evaluate(tokens.toList(), evalAngle)
            val fullRes = output.value.stripTrailingZeros().toPlainString()
            val storedBd = storedResult.replace(",", "").replace("−", "-").toBigDecimalOrNull()
            val matches = storedBd != null && storedBd.compareTo(output.value) == 0 && storedAngleMode == evalAngle.name
            lastResult = output.value
            loadedStoredResult = storedBd
            val displayStr = if (matches || storedBd == null) {
                NumberFormatter.formatResult(
                    value = output.value,
                    precision = currentSettings.precision,
                    digitGrouping = currentSettings.digitGrouping
                )
            } else {
                NumberFormatter.formatResult(
                    value = storedBd,
                    precision = currentSettings.precision,
                    digitGrouping = currentSettings.digitGrouping
                )
            }
            _uiState.update {
                it.copy(
                    displayValue = displayStr,
                    expressionText = exprText,
                    activeError = null,
                    previewError = null,
                    underflowNotice = output.underflowedToZero,
                    historyMismatchNotice = !matches,
                    justEvaluated = false
                )
            }
        } catch (_: CalcException) {
            _uiState.update {
                it.copy(
                    displayValue = storedResult,
                    expressionText = exprText,
                    activeError = null,
                    previewError = null,
                    historyMismatchNotice = true,
                    justEvaluated = false
                )
            }
        }
    }

    private fun evaluateCurrentTokens() {
        val exprDisplay = NumberFormatter.formatTokens(
            tokens = tokens,
            digitGrouping = currentSettings.digitGrouping
        )
        val angle = _uiState.value.angleMode
        try {
            val output = ExpressionEvaluator.evaluate(tokens.toList(), angle)
            captureRepeatPattern(tokens.toList(), angle)
            lastResult = output.value
            loadedStoredResult = null
            val formatted = NumberFormatter.formatResult(
                value = output.value,
                precision = currentSettings.precision,
                digitGrouping = currentSettings.digitGrouping
            )
            _uiState.update {
                it.copy(
                    displayValue = formatted,
                    expressionText = exprDisplay,
                    activeError = null,
                    previewError = null,
                    underflowNotice = output.underflowedToZero,
                    historyMismatchNotice = false,
                    justEvaluated = true,
                    resultFadeTrigger = it.resultFadeTrigger + 1
                )
            }
            if (currentSettings.saveHistory) {
                val rawResult = output.value.toCompactLiteral()
                viewModelScope.launch {
                    historyRepository.saveCalculation(
                        expression = exprDisplay,
                        result = rawResult,
                        displayResult = formatted,
                        angleMode = angle.name
                    )
                }
            }
        } catch (ex: CalcException) {
            triggerError(ex.error)
        }
    }

    private fun captureRepeatPattern(evalTokens: List<CalcToken>, angle: AngleMode) {
        lastRepeatOp = null
        lastRepeatOperand = null
        lastRepeatPrefix = null
        lastRepeatPostfix = null

        val last = evalTokens.lastOrNull() ?: return
        if (last is CalcToken.Postfix) {
            lastRepeatPostfix = last.op
            return
        }
        // Check binary op + trailing operand (Number or Constant)
        if (evalTokens.size >= 3) {
            val opToken = evalTokens[evalTokens.size - 2]
            if (opToken is CalcToken.Operator) {
                val operandVal = when (last) {
                    is CalcToken.Number -> last.raw.toBigDecimalOrNull()
                    is CalcToken.Constant -> when (last.symbol) {
                        ConstSymbol.PI -> com.example.core.math.BigDecimalMath.PI_40
                        ConstSymbol.E -> com.example.core.math.BigDecimalMath.E_40
                    }
                    else -> null
                }
                if (operandVal != null) {
                    lastRepeatOp = opToken.op
                    lastRepeatOperand = operandVal
                    return
                }
            }
        }
        // Check prefix function
        val first = evalTokens.firstOrNull()
        if (first is CalcToken.Prefix) {
            lastRepeatPrefix = first.fn
        }
    }

    private fun triggerError(error: CalcError) {
        _uiState.update {
            it.copy(
                activeError = error,
                previewError = null,
                underflowNotice = false,
                historyMismatchNotice = false,
                justEvaluated = false,
                errorTriggerCount = it.errorTriggerCount + 1
            )
        }
    }

    private fun clearAllInternal() {
        tokens.clear()
        currentNumber = ""
        lastResult = null
        lastRepeatOp = null
        lastRepeatOperand = null
        lastRepeatPrefix = null
        lastRepeatPostfix = null
        loadedStoredResult = null
        _uiState.update {
            it.copy(
                displayValue = NumberFormatter.formatRawEntry("0", currentSettings.digitGrouping),
                expressionText = "",
                activeError = null,
                previewError = null,
                underflowNotice = false,
                historyMismatchNotice = false,
                justEvaluated = false
            )
        }
    }

    private fun flushCurrentNumber() {
        if (currentNumber.isEmpty()) return
        if (currentNumber == "-") {
            tokens.add(CalcToken.UnaryMinus)
        } else {
            val normalized = if (currentNumber.endsWith(".")) {
                currentNumber.dropLast(1).ifEmpty { "0" }
            } else {
                currentNumber
            }
            tokens.add(CalcToken.Number(normalized))
        }
        currentNumber = ""
    }

    private fun refreshDisplay(triggerFade: Boolean) {
        val memFormatted = memoryValue?.takeIf { it.compareTo(BigDecimal.ZERO) != 0 }?.let {
            NumberFormatter.formatResult(
                value = it,
                precision = currentSettings.precision,
                digitGrouping = currentSettings.digitGrouping
            )
        }
        if (_uiState.value.activeError != null) {
            _uiState.update { it.copy(memoryDisplayValue = memFormatted) }
            return
        }
        if (_uiState.value.justEvaluated && lastResult != null) {
            val formatted = NumberFormatter.formatResult(
                value = lastResult!!,
                precision = currentSettings.precision,
                digitGrouping = currentSettings.digitGrouping
            )
            _uiState.update {
                it.copy(
                    displayValue = formatted,
                    expressionText = NumberFormatter.formatTokens(tokens, currentSettings.digitGrouping),
                    memoryDisplayValue = memFormatted
                )
            }
            return
        }

        val previewTokens = tokens.toMutableList()
        if (currentNumber.isNotEmpty() && currentNumber != "-") {
            previewTokens.add(CalcToken.Number(currentNumber))
        } else if (currentNumber == "-") {
            previewTokens.add(CalcToken.UnaryMinus)
        }

        val isPlainSingleNumber = tokens.isEmpty() && currentNumber.isNotEmpty()
        val exprStr = if (isPlainSingleNumber || previewTokens.isEmpty()) {
            ""
        } else {
            NumberFormatter.formatTokens(previewTokens, currentSettings.digitGrouping)
        }

        var liveUnderflow = false
        var livePreviewError: CalcError? = null
        val mainDisplay = when {
            previewTokens.isEmpty() -> {
                NumberFormatter.formatRawEntry("0", currentSettings.digitGrouping)
            }
            isPlainSingleNumber -> {
                if (currentNumber == "-") "−"
                else NumberFormatter.formatRawEntry(currentNumber, currentSettings.digitGrouping)
            }
            else -> {
                val sanitized = ExpressionEvaluator.sanitizeForGracefulEvaluation(
                    previewTokens.map { tok ->
                        if (tok is CalcToken.Number && tok.raw.endsWith(".")) {
                            CalcToken.Number(tok.raw.dropLast(1).ifEmpty { "0" })
                        } else {
                            tok
                        }
                    }
                )
                if (sanitized.isEmpty()) {
                    NumberFormatter.formatTokens(previewTokens, currentSettings.digitGrouping)
                } else {
                    try {
                        val out = ExpressionEvaluator.evaluate(sanitized, _uiState.value.angleMode)
                        liveUnderflow = out.underflowedToZero
                        NumberFormatter.formatResult(
                            value = out.value,
                            precision = currentSettings.precision,
                            digitGrouping = currentSettings.digitGrouping
                        )
                    } catch (ex: CalcException) {
                        livePreviewError = ex.error
                        "—"
                    }
                }
            }
        }

        _uiState.update {
            it.copy(
                displayValue = mainDisplay,
                expressionText = exprStr,
                memoryDisplayValue = memFormatted,
                previewError = livePreviewError,
                underflowNotice = liveUnderflow,
                resultFadeTrigger = if (triggerFade) it.resultFadeTrigger + 1 else it.resultFadeTrigger
            )
        }
    }

    private fun BigDecimal.toCompactLiteral(): String {
        val clean = this.stripTrailingZerosPreserveZero()
        if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"
        val abs = clean.abs()
        return if (abs >= BigDecimal("1e15") || abs < BigDecimal("1e-6")) {
            clean.toString().replace('E', 'e')
        } else {
            clean.toPlainString()
        }
    }

    private fun canCloseParen(): Boolean {
        var openCount = 0
        var closeCount = 0
        for (token in tokens) {
            when (token) {
                is CalcToken.OpenParen -> openCount++
                is CalcToken.CloseParen -> closeCount++
                else -> Unit
            }
        }
        if (openCount <= closeCount) return false
        if (currentNumber.isNotEmpty() && currentNumber != "-") return true
        val last = tokens.lastOrNull()
        return last is CalcToken.Number ||
            last is CalcToken.Constant ||
            last is CalcToken.CloseParen ||
            last is CalcToken.Postfix
    }

    private fun findMatchingOpenParen(list: List<CalcToken>, closeIdx: Int): Int {
        var depth = 0
        for (i in closeIdx downTo 0) {
            when (list[i]) {
                is CalcToken.CloseParen -> depth++
                is CalcToken.OpenParen -> {
                    depth--
                    if (depth == 0) return i
                }
                else -> Unit
            }
        }
        return -1
    }

    private fun significantDigitCount(raw: String): Int {
        val digitsOnly = raw.filter { it.isDigit() }
        val trimmed = digitsOnly.trimStart('0')
        return if (trimmed.isEmpty()) 1 else trimmed.length
    }

    companion object {
        fun factory(
            settingsStore: SettingsStore,
            historyRepository: HistoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CalculatorViewModel(settingsStore, historyRepository) as T
            }
        }
    }
}
