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
    POW("^")
}

enum class PrefixFunc(val label: String) {
    SIN("sin"),
    COS("cos"),
    TAN("tan"),
    LN("ln"),
    LOG("log"),
    EXP("e^"),
    SQRT("√"),
    CBRT("∛")
}

enum class PostfixOp(val label: String) {
    SQUARE("²"),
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
                    if (i < cleaned.length && (cleaned[i] == 'e' || cleaned[i] == 'E')) {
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
                    result.add(CalcToken.Operator(BinaryOp.POW))
                    result.add(CalcToken.Number("3"))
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
                cleaned.startsWith("log", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.LOG))
                    i += 3
                }
                cleaned.startsWith("ln", i) -> {
                    result.add(CalcToken.Prefix(PrefixFunc.LN))
                    i += 2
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
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t is CalcToken.Operator && (t.op == BinaryOp.MUL || t.op == BinaryOp.DIV)) {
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

        // Spec 4.2: parentheses, then power and functions, then unary minus, then × and ÷, then + and −.
        // Note: -2^2 in standard calculator vs -(2^2): in spec "power and functions, then unary minus"
        // means unary minus has lower precedence than power and functions, so -x^2 is -(x^2),
        // and sin 30^2 is sin(30^2) or (sin 30)^2 -> let's handle prefix function binding tightly to its argument
        // while unary minus wraps power!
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
            val left = parsePostfix()
            val next = peek()
            if (next is CalcToken.Operator && next.op == BinaryOp.POW) {
                advance()
                // Right-associative power, allowing unary minus in exponent like 2^-3
                val right = if (peek() is CalcToken.UnaryMinus || (peek() as? CalcToken.Operator)?.op == BinaryOp.SUB) {
                    advance()
                    ExprNode.Negate(parsePowerAndPrefix())
                } else {
                    parsePowerAndPrefix()
                }
                return ExprNode.Binary(BinaryOp.POW, left, right)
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
            is ExprNode.Fact -> BigDecimalMath.factorial(evalNode(node.inner, angleMode))
            is ExprNode.FuncCall -> {
                val arg = evalNode(node.arg, angleMode)
                when (node.fn) {
                    PrefixFunc.SIN -> BigDecimalMath.sin(arg, angleMode)
                    PrefixFunc.COS -> BigDecimalMath.cos(arg, angleMode)
                    PrefixFunc.TAN -> BigDecimalMath.tan(arg, angleMode)
                    PrefixFunc.LN -> BigDecimalMath.ln(arg)
                    PrefixFunc.LOG -> BigDecimalMath.log10(arg)
                    PrefixFunc.EXP -> BigDecimalMath.exp(arg)
                    PrefixFunc.SQRT -> BigDecimalMath.sqrt(arg)
                    PrefixFunc.CBRT -> BigDecimalMath.cbrt(arg)
                }
            }
            is ExprNode.Binary -> {
                val left = evalNode(node.left, angleMode)
                // Spec 4.4 Percent rules:
                // A + B% = A + (A * B / 100)
                // A - B% = A - (A * B / 100)
                // A * B% = A * (B / 100)
                // A / B% = A / (B / 100)
                if (node.right is ExprNode.Percent) {
                    val b = evalNode(node.right.inner, angleMode)
                    val pct = BigDecimalMath.divide(b, BigDecimal("100"))
                    return when (node.op) {
                        BinaryOp.ADD -> BigDecimalMath.add(left, BigDecimalMath.multiply(left, pct))
                        BinaryOp.SUB -> BigDecimalMath.subtract(left, BigDecimalMath.multiply(left, pct))
                        BinaryOp.MUL -> BigDecimalMath.multiply(left, pct)
                        BinaryOp.DIV -> BigDecimalMath.divide(left, pct)
                        BinaryOp.POW -> BigDecimalMath.pow(left, pct)
                    }
                }
                val right = evalNode(node.right, angleMode)
                when (node.op) {
                    BinaryOp.ADD -> BigDecimalMath.add(left, right)
                    BinaryOp.SUB -> BigDecimalMath.subtract(left, right)
                    BinaryOp.MUL -> BigDecimalMath.multiply(left, right)
                    BinaryOp.DIV -> BigDecimalMath.divide(left, right)
                    BinaryOp.POW -> BigDecimalMath.pow(left, right)
                }
            }
        }
    }
}
