package com.example.core.format

import com.example.core.expression.BinaryOp
import com.example.core.expression.CalcToken
import com.example.core.expression.PostfixOp
import com.example.core.expression.PrefixFunc
import com.example.core.math.stripTrailingZerosPreserveZero
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

object NumberFormatter {
    private val SCI_HIGH = BigDecimal("1e15")
    private val SCI_LOW = BigDecimal("1e-6")

    fun formatResult(
        value: BigDecimal,
        precision: Int = 12,
        digitGrouping: Boolean = true,
        locale: Locale = Locale.getDefault()
    ): String {
        val clean = value.stripTrailingZerosPreserveZero()
        if (clean.compareTo(BigDecimal.ZERO) == 0) {
            return localizeDigits("0", digitGrouping, locale)
        }

        val abs = clean.abs()
        val isInteger = clean.scale() <= 0

        // Scientific notation when magnitude >= 1e15 or (< 1e-6 and != 0)
        if (abs >= SCI_HIGH || abs < SCI_LOW) {
            val rounded = clean.round(MathContext(precision, RoundingMode.HALF_EVEN)).stripTrailingZerosPreserveZero()
            val formatted = formatScientific(rounded, locale)
            return localizeDigits(formatted, digitGrouping, locale)
        }

        // Spec 4.8: Integers display in full up to 15 digits.
        // Non-integers display up to `precision` significant digits (6, 8, 10, 12).
        val displayValue = if (isInteger && abs.precision() <= 15) {
            clean
        } else {
            val rounded = clean.round(MathContext(precision, RoundingMode.HALF_EVEN)).stripTrailingZerosPreserveZero()
            // Check if rounding pushed it >= 1e15
            if (rounded.abs() >= SCI_HIGH) {
                val formatted = formatScientific(rounded, locale)
                return localizeDigits(formatted, digitGrouping, locale)
            }
            rounded
        }

        val plain = displayValue.toPlainString()
        val grouped = applyGrouping(plain, digitGrouping, locale)
        return localizeDigits(grouped, digitGrouping, locale)
    }

    /**
     * Formats an in-progress raw numeric entry string (like "1000" or "0.50") without losing
     * trailing decimal points or trailing fractional zeros.
     */
    fun formatRawEntry(
        raw: String,
        digitGrouping: Boolean = true,
        locale: Locale = Locale.getDefault()
    ): String {
        if (raw.isEmpty()) return localizeDigits("0", digitGrouping, locale)
        if (raw.contains('e') || raw.contains('E')) {
            val symbols = DecimalFormatSymbols.getInstance(locale)
            val normalized = raw
                .replace('E', 'e')
                .replace('-', '−')
                .replace('.', symbols.decimalSeparator)
            return localizeDigits(normalized, digitGrouping, locale)
        }
        val grouped = applyGrouping(raw, digitGrouping, locale)
        return localizeDigits(grouped, digitGrouping, locale)
    }

    fun formatTokens(
        tokens: List<CalcToken>,
        digitGrouping: Boolean = true,
        locale: Locale = Locale.getDefault()
    ): String {
        if (tokens.isEmpty()) return ""
        val sb = StringBuilder()
        for (i in tokens.indices) {
            val token = tokens[i]
            val prev = tokens.getOrNull(i - 1)
            when (token) {
                is CalcToken.Number -> {
                    sb.append(formatRawEntry(token.raw, digitGrouping, locale))
                }
                is CalcToken.Constant -> sb.append(token.symbol.label)
                is CalcToken.Operator -> {
                    when (token.op) {
                        BinaryOp.POW, BinaryOp.EE -> sb.append(token.op.symbol)
                        else -> sb.append(" ").append(token.op.symbol).append(" ")
                    }
                }
                is CalcToken.Prefix -> {
                    sb.append(token.fn.label)
                }
                is CalcToken.Postfix -> {
                    sb.append(token.op.label)
                }
                is CalcToken.OpenParen -> {
                    sb.append("(")
                }
                is CalcToken.CloseParen -> {
                    sb.append(")")
                }
                is CalcToken.UnaryMinus -> {
                    if (prev != null && prev !is CalcToken.OpenParen && prev !is CalcToken.Prefix) {
                        sb.append("−")
                    } else {
                        sb.append("−")
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    fun formatFixedDecimal(
        value: BigDecimal,
        decimalPlaces: Int,
        digitGrouping: Boolean = true,
        locale: Locale = Locale.getDefault()
    ): String {
        val scaled = value.setScale(decimalPlaces, RoundingMode.HALF_EVEN)
        val plain = scaled.toPlainString()
        val grouped = applyGrouping(plain, digitGrouping, locale)
        return localizeDigits(grouped, digitGrouping, locale)
    }

    private fun formatScientific(value: BigDecimal, locale: Locale): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val decSep = symbols.decimalSeparator
        val sign = if (value.signum() < 0) "−" else ""
        val stripped = value.abs().stripTrailingZerosPreserveZero()
        val absStr = stripped.unscaledValue().toString()
        val exp = (absStr.length - 1).toLong() - stripped.scale().toLong()
        val mantissa = if (absStr.length == 1) {
            absStr
        } else {
            "${absStr[0]}$decSep${absStr.substring(1).trimEnd('0')}".trimEnd(decSep)
        }
        val expSign = if (exp >= 0L) "+" else ""
        return "${sign}${mantissa}e${expSign}${exp}"
    }

    private fun applyGrouping(
        plain: String,
        digitGrouping: Boolean,
        locale: Locale
    ): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val decSep = symbols.decimalSeparator
        val grpSep = symbols.groupingSeparator

        val isNeg = plain.startsWith("-") || plain.startsWith("−")
        val unsigned = if (isNeg) plain.substring(1) else plain
        val dotIndex = unsigned.indexOf('.')
        val intPart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
        val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex + 1) else null

        val groupedInt = if (digitGrouping && intPart.length > 3) {
            val sb = StringBuilder()
            var count = 0
            for (i in intPart.length - 1 downTo 0) {
                sb.append(intPart[i])
                count++
                if (count % 3 == 0 && i != 0) {
                    sb.append(grpSep)
                }
            }
            sb.reverse().toString()
        } else {
            intPart
        }

        val prefix = if (isNeg) "−" else ""
        return if (fracPart != null) {
            "$prefix$groupedInt$decSep$fracPart"
        } else {
            "$prefix$groupedInt"
        }
    }

    private fun localizeDigits(text: String, digitGrouping: Boolean, locale: Locale): String {
        // Spec 12: Arabic-Indic digits when the device language is Arabic and Digit Grouping setting is on
        if (digitGrouping && locale.language == "ar") {
            val sb = StringBuilder(text.length)
            for (ch in text) {
                if (ch in '0'..'9') {
                    sb.append(('٠'.code + (ch - '0')).toChar())
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }
        return text
    }
}
