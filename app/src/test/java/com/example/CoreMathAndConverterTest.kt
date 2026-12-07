package com.example

import com.example.core.currency.CrossRate
import com.example.core.currency.RateRules
import com.example.core.expression.ExpressionEvaluator
import com.example.core.format.NumberFormatter
import com.example.core.math.AngleMode
import com.example.core.math.BigDecimalMath
import com.example.core.math.CalcError
import com.example.core.math.CalcException
import com.example.core.units.UnitCategory
import com.example.core.units.UnitConverter
import com.example.core.units.UnitTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CoreMathAndConverterTest {

    private fun evalFormatted(
        expr: String,
        angleMode: AngleMode = AngleMode.DEG,
        precision: Int = 12
    ): String {
        val tokens = ExpressionEvaluator.tokenizeString(expr)
        val out = ExpressionEvaluator.evaluate(tokens, angleMode)
        return NumberFormatter.formatResult(out.value, precision = precision, digitGrouping = true, locale = Locale.US)
    }

    private fun assertError(expr: String, expectedError: CalcError, angleMode: AngleMode = AngleMode.DEG) {
        try {
            val tokens = ExpressionEvaluator.tokenizeString(expr)
            ExpressionEvaluator.evaluate(tokens, angleMode)
            fail("Expected $expectedError for '$expr'")
        } catch (ex: CalcException) {
            assertEquals("For '$expr'", expectedError, ex.error)
        }
    }

    @Test
    fun basicSpecExpressions_pass() {
        assertEquals("1,000", evalFormatted("125 × 8"))
        assertEquals("0.3", evalFormatted("0.1 + 0.2"))
        assertEquals("1", evalFormatted("1 ÷ 3 × 3"))
        assertEquals("14", evalFormatted("2 + 3 × 4"))
        assertEquals("20", evalFormatted("(2 + 3) × 4"))
        assertEquals("220", evalFormatted("200 + 10%"))
        assertEquals("180", evalFormatted("200 − 10%"))
        assertEquals("20", evalFormatted("200 × 10%"))
        assertEquals("2,000", evalFormatted("200 ÷ 10%"))
        assertEquals("0.5", evalFormatted("50%"))
        assertEquals("−2", evalFormatted("−5 + 3"))
    }

    @Test
    fun scientificSpecExpressions_pass() {
        assertEquals("1", evalFormatted("sin(π / 2)", AngleMode.RAD))
        assertEquals("1", evalFormatted("sin(90)", AngleMode.DEG))
        assertEquals("0.5", evalFormatted("sin 30", AngleMode.DEG))
        assertEquals("0.5", evalFormatted("cos 60", AngleMode.DEG))
        assertEquals("1", evalFormatted("tan 45", AngleMode.DEG))
        assertError("tan 90", CalcError.TanUndefined, AngleMode.DEG)
        assertEquals("12", evalFormatted("√144"))
        assertError("√−4", CalcError.NotARealNumber)
        assertEquals("−2", evalFormatted("∛−8"))
        assertEquals("1,024", evalFormatted("2 ^ 10"))
        assertEquals("5,040", evalFormatted("7!"))
        assertEquals("1", evalFormatted("0!"))
        assertError("(−1)!", CalcError.FactorialDomain)
        assertEquals("2", evalFormatted("log 100"))
        assertError("log 0", CalcError.LogPositive)
        assertEquals("1", evalFormatted("ln e"))
        assertEquals("2.71828182846", evalFormatted("e^1"))
        assertEquals("0.25", evalFormatted("1 ÷ 4"))
        assertEquals("144", evalFormatted("12²"))
        assertEquals("1", evalFormatted("0 ^ 0"))
    }

    @Test
    fun allErrorConditions_pass() {
        assertError("7 ÷ 0", CalcError.DivisionByZero)
        assertError("0 ÷ 0", CalcError.Undefined)
        assertError("√(−9)", CalcError.NotARealNumber)
        assertError("log(−5)", CalcError.LogPositive)
        assertError("ln(0)", CalcError.LogPositive)
        assertError("tan(90)", CalcError.TanUndefined, AngleMode.DEG)
        assertError("tan(π ÷ 2)", CalcError.TanUndefined, AngleMode.RAD)
        assertError("171!", CalcError.FactorialDomain)
        assertError("3.5!", CalcError.FactorialDomain)
        assertError("10 ^ 400", CalcError.Overflow)
        assertError("(2 + 3", CalcError.CheckParentheses)
        assertError("2 + 3)", CalcError.CheckParentheses)
        assertError("sin", CalcError.MissingNumber)
    }

    @Test
    fun underflowAndScientificNotation_pass() {
        val underflowTokens = ExpressionEvaluator.tokenizeString("10 ^ −400")
        val underflowOut = ExpressionEvaluator.evaluate(underflowTokens, AngleMode.DEG)
        assertTrue(underflowOut.underflowedToZero)
        assertEquals(0, underflowOut.value.compareTo(BigDecimal.ZERO))

        assertEquals(
            "1.23456789012e+15",
            NumberFormatter.formatResult(BigDecimal("1234567890123456"), 12, true, Locale.US)
        )
        assertEquals(
            "1e-7",
            NumberFormatter.formatResult(BigDecimal("0.0000001"), 12, true, Locale.US)
        )
    }

    @Test
    fun transcendentalAccuracy_matchesDoubleAcrossGrid() {
        val inputs = listOf(0.1, 0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 2.0, 2.5, 3.0)
        for (v in inputs) {
            val bd = BigDecimal.valueOf(v)
            val sinErr = kotlin.math.abs(BigDecimalMath.sin(bd, AngleMode.RAD).toDouble() - kotlin.math.sin(v))
            val cosErr = kotlin.math.abs(BigDecimalMath.cos(bd, AngleMode.RAD).toDouble() - kotlin.math.cos(v))
            val expErr = kotlin.math.abs(BigDecimalMath.exp(bd).toDouble() - kotlin.math.exp(v)) / kotlin.math.exp(v)
            val lnErr = kotlin.math.abs(BigDecimalMath.ln(bd).toDouble() - kotlin.math.ln(v))
            assertTrue("sin err $sinErr at $v", sinErr < 1e-12)
            assertTrue("cos err $cosErr at $v", cosErr < 1e-12)
            assertTrue("exp err $expErr at $v", expErr < 1e-12)
            assertTrue("ln err $lnErr at $v", lnErr < 1e-12)
        }
    }

    @Test
    fun unitConversionsAndRoundTrips_pass() {
        val meter = UnitTable.findById("meter")!!
        val foot = UnitTable.findById("foot")!!
        val yard = UnitTable.findById("yard")!!
        val feetOut = NumberFormatter.formatResult(UnitConverter.convert(BigDecimal.ONE, meter, foot), 6, true, Locale.US)
        val yardOut = NumberFormatter.formatResult(UnitConverter.convert(BigDecimal.ONE, meter, yard), 6, true, Locale.US)
        assertEquals("3.28084", feetOut)
        assertEquals("1.09361", yardOut)

        // Temperature exact checks
        val c = UnitTable.findById("celsius")!!
        val f = UnitTable.findById("fahrenheit")!!
        val k = UnitTable.findById("kelvin")!!
        assertEquals(0, UnitConverter.convert(BigDecimal("100"), c, f).compareTo(BigDecimal("212")))
        assertEquals(0, UnitConverter.convert(BigDecimal("32"), f, c).compareTo(BigDecimal.ZERO))
        assertEquals(0, UnitConverter.convert(BigDecimal.ZERO, c, k).compareTo(BigDecimal("273.15")))

        // Round-trip every unit in every category
        for (cat in UnitCategory.entries) {
            val units = UnitTable.unitsFor(cat)
            val base = units.first()
            for (u in units) {
                val forward = UnitConverter.convert(BigDecimal("42.5"), base, u)
                val back = UnitConverter.convert(forward, u, base)
                val relErr = back.subtract(BigDecimal("42.5")).abs().toDouble() / 42.5
                assertTrue("Round-trip failed for ${u.id}: $back", relErr < 1e-12)
            }
        }
    }

    @Test
    fun currencyCrossRatesAndMinorUnits_pass() {
        val usdRate = BigDecimal("1.0580")
        val inrRate = BigDecimal("88.62337")
        val converted = CrossRate.convert(BigDecimal("100"), usdRate, inrRate)
        val formatted = NumberFormatter.formatFixedDecimal(converted, RateRules.minorUnits("INR"), true, Locale.US)
        assertEquals("8,376.50", formatted)

        assertEquals(0, RateRules.minorUnits("JPY"))
        assertEquals(0, RateRules.minorUnits("KRW"))
        assertEquals(3, RateRules.minorUnits("BHD"))
        assertEquals(3, RateRules.minorUnits("KWD"))
        assertEquals(2, RateRules.minorUnits("USD"))
    }

    @Test
    fun gracefulSanitization_andParenthesizedPostfix_pass() {
        val mulTrailing = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("9 × 9 ×")
        )
        assertEquals("81", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(mulTrailing, AngleMode.DEG).value, 12, true, Locale.US))

        val unclosed = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("2 × (3 + 4")
        )
        assertEquals("14", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(unclosed, AngleMode.DEG).value, 12, true, Locale.US))

        val trailingFunc = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("2 + sin(")
        )
        assertEquals("2", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(trailingFunc, AngleMode.DEG).value, 12, true, Locale.US))

        assertEquals("0.25", evalFormatted("sin(30)²", AngleMode.DEG))
    }

    @Test
    fun worldCurrencyCatalog_coversAllCountriesAndSearchesByCountry() {
        val entries = com.example.core.currency.CountryCurrencyCatalog.entries
        assertTrue("Expected 150+ world currencies, got ${entries.size}", entries.size >= 150)

        val dummyRates = entries.map {
            com.example.core.currency.CurrencyInfo(
                code = it.code,
                name = it.name,
                rateToBase = BigDecimal.ONE,
                base = "EUR",
                fetchedAt = 0L,
                source = "test"
            )
        }
        val germanyMatches = dummyRates.filter {
            com.example.core.currency.CountryCurrencyCatalog.matches(it, "Germany")
        }
        assertTrue(germanyMatches.any { it.code == "EUR" })

        val nigeriaMatches = dummyRates.filter {
            com.example.core.currency.CountryCurrencyCatalog.matches(it, "Nigeria")
        }
        assertEquals(listOf("NGN"), nigeriaMatches.map { it.code })

        val asiaEuro = dummyRates.filter {
            com.example.core.currency.CountryCurrencyCatalog.matches(
                it,
                "Nepal",
                com.example.core.currency.WorldRegion.ASIA
            )
        }
        assertEquals(listOf("NPR"), asiaEuro.map { it.code })

        assertEquals(0, RateRules.minorUnits("VND"))
        assertEquals(0, RateRules.minorUnits("XOF"))
        assertEquals(3, RateRules.minorUnits("IQD"))
    }
}
