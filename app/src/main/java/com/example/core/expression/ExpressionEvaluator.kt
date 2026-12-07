package com.example.core.expression

import com.example.core.math.AngleMode
import com.example.core.math.BigDecimalMath
import com.example.core.math.CalcError
import com.example.core.math.CalcException
import java.math.BigDecimal

enum class BinaryOp(val symbol: String) {
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷"),
    POW("^"),
    YROOT("ʸ√"),
    LOG_BASE("logᵧ"),
    MOD("mod"),
    NCR("nCr"),
    NPR("nPr"),
    EE("E")
}

enum class PrefixFunc(val label: String) {
    SIN("sin"),
    COS("cos"),
    TAN("tan"),
    ASIN("sin⁻¹"),
    ACOS("cos⁻¹"),
    ATAN("tan⁻¹"),
    SINH("sinh"),
    COSH("cosh"),
    TANH("tanh"),
    ASINH("sinh⁻¹"),
    ACOSH("cosh⁻¹"),
    ATANH("tanh⁻¹"),
    LN("ln"),
    LOG("log"),
    LOG2("log₂"),
    EXP("e^"),
    EXP10("10^"),
    EXP2("2^"),
    SQRT("√"),
    CBRT("∛"),
    ABS("abs")
}

enum class PostfixOp(val label: String) {
    SQUARE("²"),
    CUBE("³"),
    FACTORIAL("!"),
    PERCENT("%")
}

enum class ConstSymbol(val label: String) {
    PI("π"),
    E("e")
}

sealed interface CalcToken {
    data class Number(val raw: String) : CalcToken
    data class Constant(val symbol: ConstSymbol) : CalcToken
    data class Operator(val op: BinaryOp) : CalcToken
    data class Prefix(val fn: PrefixFunc) : CalcToken
    data class Postfix(val op: PostfixOp) : CalcToken
    data object OpenParen : CalcToken
    data object CloseParen : CalcToken
    data object UnaryMinus : CalcToken
}

data class EvalOutput(
    val value: BigDecimal,
    val underflowedToZero: Boolean = false
)

/**
 * Pure tokenizer/parser/evaluator implementing exact precedence, implicit multiplication,
 * percent rules (Section 4.4), and all error cases (Section 4.6).
 */
object ExpressionEvaluator {

    fun evaluate(tokens: List<CalcToken>, angleMode: AngleMode): EvalOutput {
        if (tokens.isEmpty()) {
            throw CalcException(CalcError.MissingNumber)
        }
        val expanded = insertImplicitMultiplication(tokens)
        val parser = Parser(expanded, angleMode)
        val node = parser.parseExpression()
        if (!parser.isAtEnd()) {
            val next = parser.peek()
            if (next is CalcToken.CloseParen) {
                throw CalcException(CalcError.CheckParentheses)
            }
            throw CalcException(CalcError.MissingNumber)
        }
        val raw = evalNode(node, angleMode)
        val range = BigDecimalMath.checkRange(raw)
        return EvalOutput(range.value, range.underflowedToZero)
    }

    /**
     * Cleans trailing incomplete tokens (e.g. "9 × 9 ×" -> "9 × 9", "2 + sin(" -> "2")
     * and balances unclosed parentheses so live preview and partial expressions evaluate error-free.
     */
    fun sanitizeForGracefulEvaluation(tokens: List<CalcToken>): List<CalcToken> {
        if (tokens.isEmpty()) return emptyList()
        val out = tokens.toMutableList()

        while (out.isNotEmpty()) {
            when (out.last()) {
                is CalcToken.Operator,
                is CalcToken.UnaryMinus,
                is CalcToken.Prefix,
                is CalcToken.OpenParen -> out.removeAt(out.lastIndex)
                else -> break
            }
        }
        if (out.isEmpty()) return emptyList()

        var openCount = 0
        var closeCount = 0
        for (token in out) {
            when (token) {
                is CalcToken.OpenParen -> openCount++
                is CalcToken.CloseParen -> closeCount++
                else -> Unit
            }
        }
        repeat((openCount - closeCount).coerceAtLeast(0)) {
            out.add(CalcToken.CloseParen)
        }
        return out
    }

    /**
     * Parses a displayable string expression back into tokens (used for History reopen/recalculate
     * and Unit tests).
     */
    fun tokenizeString(expr: String): List<CalcToken> {
        val cleaned = expr.replace(",", "").replace(" ", "")
        val result = mutableListOf<CalcToken>()
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < cleaned.length && (cleaned[i].isDigit() || cleaned[i] == '.')) {
                        i++
                    }
                    // Handle scientific notation exponent e.g. 1.2e+15 or 1.2e-6
                    if (i < cleaned.length && cleaned[i] == 'e') {
                        val nextIdx = i + 1
                        if (nextIdx < cleaned.length && (cleaned[nextIdx] == '+' || cleaned[nextIdx] == '-' || cleaned[nextIdx].isDigit())) {
                            i++
                            if (i < cleaned.length && (cleaned[i] == '+' || cleaned[i] == '-')) i++
                            while (i < cleaned.length && cleaned[i].isDigit()) i++
                        }
                    }
                    result.add(CalcToken.Number(cleaned.substring(start, i)))
                }
                ch == '(' -> {
                    result.add(CalcToken.OpenParen)
                    i++
                }
                ch == ')' -> {
                    result.add(CalcToken.CloseParen)
                    i++
                }
                ch == '+' -> {
                    result.add(CalcToken.Operator(BinaryOp.ADD))
                    i++
                }
                ch == '-' || ch == '−' -> {
                    val prev = result.lastOrNull()
                    if (prev == null || prev is CalcToken.Operator || prev is CalcToken.OpenParen || prev is CalcToken.Prefix || prev is CalcToken.UnaryMinus) {
                        result.add(CalcToken.UnaryMinus)
                    } else {
                        result.add(CalcToken.Operator(BinaryOp.SUB))
                    }
                    i++
                }
                ch == '*' || ch == '×' -> {
                    result.add(CalcToken.Operator(BinaryOp.MUL))
                    i++
                }
                ch == '/' || ch == '÷' -> {
                    result.add(CalcToken.Operator(BinaryOp.DIV))
                    i++
                }
                ch == '^' -> {
                    result.add(CalcToken.Operator(BinaryOp.POW))
                    i++
                }
                ch == 'E' -> {
                    result.add(CalcToken.Operator(BinaryOp.EE))
                    i++
                }
                ch == '%' -> {
                    result.add(CalcToken.Postfix(PostfixOp.PERCENT))
                    i++
                }
                ch == '!' -> {
                    result.add(CalcToken.Postfix(PostfixOp.FACTORIAL))
                    i++
                }
                ch == '²' -> {
                    result.add(CalcToken.Postfix(PostfixOp.SQUARE))
                    i++
                }
                ch == '³' -> {
                    result.add(CalcToken.Postfix(PostfixOp.CUBE))
                    i++
                }
                ch == 'π' -> {
                    result.add(CalcToken.Constant(ConstSymbol.PI))
                    i++
                }
                ch == '√' -> {
                    result.add(CalcToken.Prefix(PrefixFunc.SQRT))
                    i++
                }
                ch == '∛' -> {
                    result.add(CalcToken.Prefix(PrefixFunc.CBRT))
                    i++
                }
                cleaned.startsWith("ʸ√", i) -> {
                    result.add(CalcToken.Operator(BinaryOp.YROOT))
                    i += 2
                }
                cleaned.startsWith("sinh⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ASINH))
                    i += 6
                }
                cleaned.startsWith("cosh⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ACOSH))
                    i += 6
                }
                cleaned.startsWith("tanh⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ATANH))
                    i += 6
                }
                cleaned.startsWith("sinh", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.SINH))
                    i += 4
                }
                cleaned.startsWith("cosh", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.COSH))
                    i += 4
                }
                cleaned.startsWith("tanh", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.TANH))
                    i += 4
                }
                cleaned.startsWith("sin⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ASIN))
                    i += 5
                }
                cleaned.startsWith("cos⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ACOS))
                    i += 5
                }
                cleaned.startsWith("tan⁻¹", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ATAN))
                    i += 5
                }
                cleaned.startsWith("sin", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.SIN))
                    i += 3
                }
                cleaned.startsWith("cos", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.COS))
                    i += 3
                }
                cleaned.startsWith("tan", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.TAN))
                    i += 3
                }
                cleaned.startsWith("log₂", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.LOG2))
                    i += 4
                }
                cleaned.startsWith("logᵧ", i) -> {
                    result.add(CalcToken.Operator(BinaryOp.LOG_BASE))
                    i += 4
                }
                cleaned.startsWith("log", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.LOG))
                    i += 3
                }
                cleaned.startsWith("ln", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.LN))
                    i += 2
                }
                cleaned.startsWith("abs", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.ABS))
                    i += 3
                }
                cleaned.startsWith("mod", i) -> {
                    result.add(CalcToken.Operator(BinaryOp.MOD))
                    i += 3
                }
                cleaned.startsWith("nCr", i) -> {
                    result.add(CalcToken.Operator(BinaryOp.NCR))
                    i += 3
                }
                cleaned.startsWith("nPr", i) -> {
                    result.add(CalcToken.Operator(BinaryOp.NPR))
                    i += 3
                }
                cleaned.startsWith("e^", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.EXP))
                    i += 2
                }
                ch == 'e' -> {
                    result.add(CalcToken.Constant(ConstSymbol.E))
                    i++
                }
                else -> {
                    i++
                }
            }
        }
        return result
    }

    private fun insertImplicitMultiplication(tokens: List<CalcToken>): List<CalcToken> {
        val out = mutableListOf<CalcToken>()
        for (token in tokens) {
            val prev = out.lastOrNull()
            if (prev != null && needsImplicitMul(prev, token)) {
                out.add(CalcToken.Operator(BinaryOp.MUL))
            }
            out.add(token)
        }
        return out
    }

    private fun needsImplicitMul(prev: CalcToken, next: CalcToken): Boolean {
        val prevIsValueEnd = prev is CalcToken.Number ||
            prev is CalcToken.Constant ||
            prev is CalcToken.CloseParen ||
            prev is CalcToken.Postfix
        val nextIsValueStart = next is CalcToken.Number ||
            next is CalcToken.Constant ||
            next is CalcToken.OpenParen ||
            next is CalcToken.Prefix
        if (!prevIsValueEnd || !nextIsValueStart) return false
        // Avoid inserting * between Number and Number
        if (prev is CalcToken.Number && next is CalcToken.Number) return false
        return true
    }

    private sealed interface ExprNode {
        data class Literal(val value: BigDecimal) : ExprNode
        data class Negate(val inner: ExprNode) : ExprNode
        data class Percent(val inner: ExprNode) : ExprNode
        data class FuncCall(val fn: PrefixFunc, val arg: ExprNode) : ExprNode
        data class Square(val inner: ExprNode) : ExprNode
        data class Cube(val inner: ExprNode) : ExprNode
        data class Fact(val inner: ExprNode) : ExprNode
        data class Binary(val op: BinaryOp, val left: ExprNode, val right: ExprNode) : ExprNode
    }

    private class Parser(
        private val tokens: List<CalcToken>,
        private val angleMode: AngleMode
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        fun peek(): CalcToken? = tokens.getOrNull(pos)
        private fun advance(): CalcToken = tokens[pos++]

        fun parseExpression(): ExprNode = parseAdditive()

        private fun parseAdditive(): ExprNode {
            var left = parseMultiplicative()
            while (true) {
                val t = peek()
                if (t is CalcToken.Operator && (t.op == BinaryOp.ADD || t.op == BinaryOp.SUB)) {
                    advance()
                    val right = parseMultiplicative()
                    left = ExprNode.Binary(t.op, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMultiplicative(): ExprNode {
            var left = parseCombinatorics()
            while (true) {
                val t = peek()
                if (t is CalcToken.Operator && (t.op == BinaryOp.MUL || t.op == BinaryOp.DIV || t.op == BinaryOp.MOD)) {
                    advance()
                    val right = parseCombinatorics()
                    left = ExprNode.Binary(t.op, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseCombinatorics(): ExprNode {
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t is CalcToken.Operator && (t.op == BinaryOp.NCR || t.op == BinaryOp.NPR)) {
                    advance()
                    val right = parseUnary()
                    left = ExprNode.Binary(t.op, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): ExprNode {
            val t = peek()
            if (t is CalcToken.UnaryMinus || (t is CalcToken.Operator && t.op == BinaryOp.SUB)) {
                advance()
                return ExprNode.Negate(parseUnary())
            }
            return parsePowerAndPrefix()
        }

        private fun parsePowerAndPrefix(): ExprNode {
            val t = peek()
            if (t is CalcToken.UnaryMinus || (t is CalcToken.Operator && t.op == BinaryOp.SUB)) {
                advance()
                return ExprNode.Negate(parsePowerAndPrefix())
            }
            if (t is CalcToken.Prefix && tokens.getOrNull(pos + 1) !is CalcToken.OpenParen) {
                advance()
                val arg = parsePowerAndPrefix()
                return ExprNode.FuncCall(t.fn, arg)
            }
            val left = parseSciExponent()
            val next = peek()
            if (next is CalcToken.Operator &&
                (next.op == BinaryOp.POW || next.op == BinaryOp.YROOT || next.op == BinaryOp.LOG_BASE)
            ) {
                advance()
                val right = if (peek() is CalcToken.UnaryMinus || (peek() as? CalcToken.Operator)?.op == BinaryOp.SUB) {
                    advance()
                    ExprNode.Negate(parsePowerAndPrefix())
                } else {
                    parsePowerAndPrefix()
                }
                return ExprNode.Binary(next.op, left, right)
            }
            return left
        }

        private fun parseSciExponent(): ExprNode {
            var left = parsePostfix()
            while (true) {
                val t = peek()
                if (t is CalcToken.Operator && t.op == BinaryOp.EE) {
                    advance()
                    val right = if (peek() is CalcToken.UnaryMinus || (peek() as? CalcToken.Operator)?.op == BinaryOp.SUB) {
                        advance()
                        ExprNode.Negate(parsePostfix())
                    } else {
                        parsePostfix()
                    }
                    left = ExprNode.Binary(BinaryOp.EE, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parsePostfix(): ExprNode {
            var node = parsePrimary()
            while (true) {
                val t = peek()
                if (t is CalcToken.Postfix) {
                    advance()
                    node = when (t.op) {
                        PostfixOp.SQUARE -> ExprNode.Square(node)
                        PostfixOp.CUBE -> ExprNode.Cube(node)
                        PostfixOp.FACTORIAL -> ExprNode.Fact(node)
                        PostfixOp.PERCENT -> ExprNode.Percent(node)
                    }
                } else {
                    break
                }
            }
            return node
        }

        private fun parsePrimary(): ExprNode {
            val t = peek() ?: throw CalcException(CalcError.MissingNumber)
            return when (t) {
                is CalcToken.Number -> {
                    advance()
                    val bd = try {
                        BigDecimal(t.raw)
                    } catch (_: NumberFormatException) {
                        throw CalcException(CalcError.MissingNumber)
                    }
                    ExprNode.Literal(bd)
                }
                is CalcToken.Constant -> {
                    advance()
                    val valBd = when (t.symbol) {
                        ConstSymbol.PI -> BigDecimalMath.PI_40
                        ConstSymbol.E -> BigDecimalMath.E_40
                    }
                    ExprNode.Literal(valBd)
                }
                is CalcToken.OpenParen -> {
                    advance()
                    if (peek() is CalcToken.CloseParen) {
                        throw CalcException(CalcError.MissingNumber)
                    }
                    if (isAtEnd()) {
                        throw CalcException(CalcError.CheckParentheses)
                    }
                    val inner = parseExpression()
                    val close = peek()
                    if (close !is CalcToken.CloseParen) {
                        throw CalcException(CalcError.CheckParentheses)
                    }
                    advance()
                    inner
                }
                is CalcToken.Prefix -> {
                    if (tokens.getOrNull(pos + 1) is CalcToken.OpenParen) {
                        advance()
                        val arg = parsePrimary()
                        ExprNode.FuncCall(t.fn, arg)
                    } else {
                        throw CalcException(CalcError.MissingNumber)
                    }
                }
                is CalcToken.CloseParen -> throw CalcException(CalcError.CheckParentheses)
                is CalcToken.Operator, is CalcToken.Postfix, is CalcToken.UnaryMinus -> {
                    throw CalcException(CalcError.MissingNumber)
                }
            }
        }
    }

    private fun evalNode(node: ExprNode, angleMode: AngleMode): BigDecimal {
        return when (node) {
            is ExprNode.Literal -> node.value
            is ExprNode.Negate -> evalNode(node.inner, angleMode).negate()
            is ExprNode.Percent -> {
                val v = evalNode(node.inner, angleMode)
                BigDecimalMath.divide(v, BigDecimal("100"))
            }
            is ExprNode.Square -> BigDecimalMath.square(evalNode(node.inner, angleMode))
            is ExprNode.Cube -> BigDecimalMath.cube(evalNode(node.inner, angleMode))
            is ExprNode.Fact -> BigDecimalMath.factorial(evalNode(node.inner, angleMode))
            is ExprNode.FuncCall -> {
                val arg = evalNode(node.arg, angleMode)
                when (node.fn) {
                    PrefixFunc.SIN -> BigDecimalMath.sin(arg, angleMode)
                    PrefixFunc.COS -> BigDecimalMath.cos(arg, angleMode)
                    PrefixFunc.TAN -> BigDecimalMath.tan(arg, angleMode)
                    PrefixFunc.ASIN -> BigDecimalMath.asin(arg, angleMode)
                    PrefixFunc.ACOS -> BigDecimalMath.acos(arg, angleMode)
                    PrefixFunc.ATAN -> BigDecimalMath.atan(arg, angleMode)
                    PrefixFunc.SINH -> BigDecimalMath.sinh(arg)
                    PrefixFunc.COSH -> BigDecimalMath.cosh(arg)
                    PrefixFunc.TANH -> BigDecimalMath.tanh(arg)
                    PrefixFunc.ASINH -> BigDecimalMath.asinh(arg)
                    PrefixFunc.ACOSH -> BigDecimalMath.acosh(arg)
                    PrefixFunc.ATANH -> BigDecimalMath.atanh(arg)
                    PrefixFunc.LN -> BigDecimalMath.ln(arg)
                    PrefixFunc.LOG -> BigDecimalMath.log10(arg)
                    PrefixFunc.LOG2 -> BigDecimalMath.log2(arg)
                    PrefixFunc.EXP -> BigDecimalMath.exp(arg)
                    PrefixFunc.EXP10 -> BigDecimalMath.exp10(arg)
                    PrefixFunc.EXP2 -> BigDecimalMath.exp2(arg)
                    PrefixFunc.SQRT -> BigDecimalMath.sqrt(arg)
                    PrefixFunc.CBRT -> BigDecimalMath.cbrt(arg)
                    PrefixFunc.ABS -> BigDecimalMath.abs(arg)
                }
            }
            is ExprNode.Binary -> {
                val left = evalNode(node.left, angleMode)
                // Spec 4.4 Percent rules:
                if (node.right is ExprNode.Percent) {
                    val b = evalNode(node.right.inner, angleMode)
                    val pct = BigDecimalMath.divide(b, BigDecimal("100"))
                    return when (node.op) {
                        BinaryOp.ADD -> BigDecimalMath.add(left, BigDecimalMath.multiply(left, pct))
                        BinaryOp.SUB -> BigDecimalMath.subtract(left, BigDecimalMath.multiply(left, pct))
                        BinaryOp.MUL -> BigDecimalMath.multiply(left, pct)
                        BinaryOp.DIV -> BigDecimalMath.divide(left, pct)
                        BinaryOp.POW -> BigDecimalMath.pow(left, pct)
                        BinaryOp.YROOT -> BigDecimalMath.yroot(left, pct)
                        BinaryOp.LOG_BASE -> BigDecimalMath.logBase(left, pct)
                        BinaryOp.MOD -> BigDecimalMath.mod(left, pct)
                        BinaryOp.NCR -> BigDecimalMath.nCr(left, pct)
                        BinaryOp.NPR -> BigDecimalMath.nPr(left, pct)
                        BinaryOp.EE -> BigDecimalMath.scaleExp10(left, pct)
                    }
                }
                val right = evalNode(node.right, angleMode)
                when (node.op) {
                    BinaryOp.ADD -> BigDecimalMath.add(left, right)
                    BinaryOp.SUB -> BigDecimalMath.subtract(left, right)
                    BinaryOp.MUL -> BigDecimalMath.multiply(left, right)
                    BinaryOp.DIV -> BigDecimalMath.divide(left, right)
                    BinaryOp.POW -> BigDecimalMath.pow(left, right)
                    BinaryOp.YROOT -> BigDecimalMath.yroot(left, right)
                    BinaryOp.LOG_BASE -> BigDecimalMath.logBase(left, right)
                    BinaryOp.MOD -> BigDecimalMath.mod(left, right)
                    BinaryOp.NCR -> BigDecimalMath.nCr(left, right)
                    BinaryOp.NPR -> BigDecimalMath.nPr(left, right)
                    BinaryOp.EE -> BigDecimalMath.scaleExp10(left, right)
                }
            }
        }
    }
}
