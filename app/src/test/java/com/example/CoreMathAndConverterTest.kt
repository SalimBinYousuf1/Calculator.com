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
        assertError("10 ^ 100001", CalcError.Overflow)
        assertError("4 ^ 444444", CalcError.Overflow)
        assertError("(2 + 3", CalcError.CheckParentheses)
        assertError("2 + 3)", CalcError.CheckParentheses)
        assertError("sin", CalcError.MissingNumber)
    }

    @Test
    fun underflowAndScientificNotation_pass() {
        val underflowTokens = ExpressionEvaluator.tokenizeString("10 ^ −100001")
        val underflowOut = ExpressionEvaluator.evaluate(underflowTokens, AngleMode.DEG)
        assertTrue(underflowOut.underflowedToZero)
        assertEquals(0, underflowOut.value.compareTo(BigDecimal.ZERO))

        // High-magnitude powers & exponentials compute accurately beyond Double.MAX_VALUE
        assertEquals("2.06365051225e+267", evalFormatted("4 ^ 444"))
        assertEquals("2.20131364293e+310", evalFormatted("5 ^ 444"))
        assertEquals("1e+500", evalFormatted("10 ^ 500"))
        assertTrue(evalFormatted("4 ^ 4444").endsWith("e+2675"))
        assertTrue(evalFormatted("e^1000").endsWith("e+434"))
        assertEquals("1e-133", evalFormatted("∛(10 ^ −399)"))
        assertEquals("1e-200", evalFormatted("√(10 ^ −400)"))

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
        val r = UnitTable.findById("rankine")!!
        assertEquals(0, UnitConverter.convert(BigDecimal("100"), c, f).compareTo(BigDecimal("212")))
        assertEquals(0, UnitConverter.convert(BigDecimal("32"), f, c).compareTo(BigDecimal.ZERO))
        assertEquals(0, UnitConverter.convert(BigDecimal.ZERO, c, k).compareTo(BigDecimal("273.15")))
        assertEquals(0, UnitConverter.convert(BigDecimal.ZERO, c, r).compareTo(BigDecimal("491.67")))

        // Expanded categories checks
        assertEquals(14, UnitCategory.entries.size)
        val kwh = UnitTable.findById("kilowatt_hour")!!
        val joule = UnitTable.findById("joule")!!
        assertEquals(0, UnitConverter.convert(BigDecimal.ONE, kwh, joule).compareTo(BigDecimal("3600000")))

        val atm = UnitTable.findById("atmosphere")!!
        val pascal = UnitTable.findById("pascal")!!
        assertEquals(0, UnitConverter.convert(BigDecimal.ONE, atm, pascal).compareTo(BigDecimal("101325")))

        val byteUnit = UnitTable.findById("byte")!!
        val bitUnit = UnitTable.findById("bit")!!
        assertEquals(0, UnitConverter.convert(BigDecimal.ONE, byteUnit, bitUnit).compareTo(BigDecimal("8")))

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

    @Test
    fun advancedMathOperations_andDomainErrors_pass() {
        // Inverse trig in DEG and RAD
        assertEquals("30", evalFormatted("sin⁻¹(0.5)", AngleMode.DEG))
        assertEquals("60", evalFormatted("cos⁻¹(0.5)", AngleMode.DEG))
        assertEquals("45", evalFormatted("tan⁻¹(1)", AngleMode.DEG))
        assertEquals("0", evalFormatted("tan⁻¹(0)", AngleMode.RAD))
        val asinRad = BigDecimalMath.asin(BigDecimal.ONE, AngleMode.RAD)
        assertTrue(kotlin.math.abs(asinRad.toDouble() - kotlin.math.PI / 2.0) < 1e-12)
        val atanBig = BigDecimalMath.atan(BigDecimal("2.5"), AngleMode.RAD)
        assertTrue(kotlin.math.abs(atanBig.toDouble() - kotlin.math.atan(2.5)) < 1e-12)

        // Hyperbolic & inverse hyperbolic
        assertEquals("0", evalFormatted("sinh(0)"))
        assertEquals("1", evalFormatted("cosh(0)"))
        assertEquals("0", evalFormatted("tanh(0)"))
        val sinhVal = BigDecimalMath.sinh(BigDecimal("1.5"))
        val coshVal = BigDecimalMath.cosh(BigDecimal("1.5"))
        val tanhVal = BigDecimalMath.tanh(BigDecimal("1.5"))
        assertTrue(kotlin.math.abs(sinhVal.toDouble() - kotlin.math.sinh(1.5)) < 1e-12)
        assertTrue(kotlin.math.abs(coshVal.toDouble() - kotlin.math.cosh(1.5)) < 1e-12)
        assertTrue(kotlin.math.abs(tanhVal.toDouble() - kotlin.math.tanh(1.5)) < 1e-12)

        // Round-trip inverse hyperbolic
        val asinhRt = BigDecimalMath.asinh(sinhVal)
        val acoshRt = BigDecimalMath.acosh(coshVal)
        val atanhRt = BigDecimalMath.atanh(tanhVal)
        assertTrue(kotlin.math.abs(asinhRt.toDouble() - 1.5) < 1e-12)
        assertTrue(kotlin.math.abs(acoshRt.toDouble() - 1.5) < 1e-12)
        assertTrue(kotlin.math.abs(atanhRt.toDouble() - 1.5) < 1e-12)

        // Small-x accuracy for asinh/sinh
        val tiny = BigDecimal("1e-7")
        val asinhTiny = BigDecimalMath.asinh(BigDecimalMath.sinh(tiny))
        assertTrue(asinhTiny.subtract(tiny).abs() < BigDecimal("1e-30"))

        // Logarithms, powers, roots, cube, abs
        assertEquals("10", evalFormatted("log₂(1024)"))
        assertEquals("3", evalFormatted("8 logᵧ 2"))
        assertEquals("2", evalFormatted("16 ʸ√ 4"))
        assertEquals("−2", evalFormatted("(−32) ʸ√ 5"))
        assertEquals("8", evalFormatted("2³"))
        assertEquals("42.5", evalFormatted("abs(−42.5)"))

        // Combinatorics, modulo, and EE scientific notation
        assertEquals("2", evalFormatted("17 mod 5"))
        assertEquals("120", evalFormatted("10 nCr 3"))
        assertEquals("60", evalFormatted("5 nPr 3"))
        assertEquals("499,500", evalFormatted("1000 nCr 2"))
        assertEquals("2,500", evalFormatted("2.5E3"))
        assertEquals("0.003", evalFormatted("6 ÷ 2E3"))
        assertEquals("0.002", evalFormatted("2E−3"))

        // Domain errors
        assertError("sin⁻¹(2)", CalcError.NotARealNumber)
        assertError("cos⁻¹(−1.5)", CalcError.NotARealNumber)
        assertError("cosh⁻¹(0.5)", CalcError.NotARealNumber)
        assertError("tanh⁻¹(1)", CalcError.Undefined)
        assertError("tanh⁻¹(2)", CalcError.NotARealNumber)
        assertError("(−16) ʸ√ 4", CalcError.NotARealNumber)
        assertError("16 ʸ√ 0", CalcError.DivisionByZero)
        assertError("5 mod 0", CalcError.DivisionByZero)
        assertError("3 nCr 5", CalcError.CombinatoricsDomain)
        assertError("3.5 nPr 2", CalcError.CombinatoricsDomain)
        assertError("8 logᵧ 1", CalcError.Undefined)

        // Graceful trailing operator sanitization for advanced ops
        val trailingYRoot = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("16 ʸ√")
        )
        assertEquals("16", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(trailingYRoot, AngleMode.DEG).value, 12, true, Locale.US))
        val trailingNcr = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("10 nCr")
        )
        assertEquals("10", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(trailingNcr, AngleMode.DEG).value, 12, true, Locale.US))
        val trailingAsin = ExpressionEvaluator.sanitizeForGracefulEvaluation(
            ExpressionEvaluator.tokenizeString("2 + sin⁻¹(")
        )
        assertEquals("2", NumberFormatter.formatResult(ExpressionEvaluator.evaluate(trailingAsin, AngleMode.DEG).value, 12, true, Locale.US))
    }
}
