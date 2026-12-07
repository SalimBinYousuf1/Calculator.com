package com.example.core.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

enum class AngleMode {
    DEG, RAD
}

sealed class CalcError(val code: String) {
    data object DivisionByZero : CalcError("div_zero")
    data object Undefined : CalcError("undefined")
    data object NotARealNumber : CalcError("not_real")
    data object LogPositive : CalcError("log_positive")
    data object TanUndefined : CalcError("tan_undefined")
    data object FactorialDomain : CalcError("factorial")
    data object Overflow : CalcError("overflow")
    data object CheckParentheses : CalcError("parens")
    data object MissingNumber : CalcError("missing_number")
}

class CalcException(val error: CalcError) : RuntimeException(error.code)

object BigDecimalMath {
    val MC_34 = MathContext(34, RoundingMode.HALF_EVEN)
    val MC_40 = MathContext(40, RoundingMode.HALF_EVEN)

    val PI_40 = BigDecimal("3.1415926535897932384626433832795028841972")
    val E_40 = BigDecimal("2.7182818284590452353602874713526624977572")
    val PI_34: BigDecimal = PI_40.round(MC_34)
    val E_34: BigDecimal = E_40.round(MC_34)

    private val TWO = BigDecimal.valueOf(2)
    private val THREE = BigDecimal.valueOf(3)
    private val FOUR = BigDecimal.valueOf(4)
    private val TEN = BigDecimal.TEN
    private val HALF = BigDecimal("0.5")
    private val DEG_180 = BigDecimal("180")
    private val DEG_360 = BigDecimal("360")
    private val DEG_90 = BigDecimal("90")

    private val LN2_40 = BigDecimal("0.6931471805599453094172321214581765680755")
    private val LN10_40 = BigDecimal("2.3025850929940456840179914546843642076011")

    val MAX_MAGNITUDE = BigDecimal("1e308")
    val MIN_MAGNITUDE = BigDecimal("1e-308")
    private val ZERO_TOLERANCE = BigDecimal("1e-32")

    data class RangeResult(
        val value: BigDecimal,
        val underflowedToZero: Boolean = false
    )

    fun checkRange(value: BigDecimal): RangeResult {
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return RangeResult(BigDecimal.ZERO, underflowedToZero = false)
        }
        val abs = value.abs()
        if (abs > MAX_MAGNITUDE) {
            throw CalcException(CalcError.Overflow)
        }
        if (abs < MIN_MAGNITUDE) {
            return RangeResult(BigDecimal.ZERO, underflowedToZero = true)
        }
        return RangeResult(value.round(MC_34).stripTrailingZerosPreserveZero(), underflowedToZero = false)
    }

    fun add(a: BigDecimal, b: BigDecimal): BigDecimal = a.add(b, MC_34)

    fun subtract(a: BigDecimal, b: BigDecimal): BigDecimal = a.subtract(b, MC_34)

    fun multiply(a: BigDecimal, b: BigDecimal): BigDecimal = a.multiply(b, MC_34)

    fun divide(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.compareTo(BigDecimal.ZERO) == 0) {
            if (a.compareTo(BigDecimal.ZERO) == 0) {
                throw CalcException(CalcError.Undefined)
            }
            throw CalcException(CalcError.DivisionByZero)
        }
        return a.divide(b, MC_34)
    }

    fun reciprocal(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) == 0) {
            throw CalcException(CalcError.DivisionByZero)
        }
        return BigDecimal.ONE.divide(x, MC_34)
    }

    fun square(x: BigDecimal): BigDecimal {
        val result = x.multiply(x, MC_40)
        return checkRange(result).value
    }

    fun sqrt(x: BigDecimal): BigDecimal {
        val cmp = x.compareTo(BigDecimal.ZERO)
        if (cmp < 0) throw CalcException(CalcError.NotARealNumber)
        if (cmp == 0) return BigDecimal.ZERO
        return sqrt40(x).round(MC_34).stripTrailingZerosPreserveZero()
    }

    internal fun sqrt40(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        // Initial guess using scaled double or bit length
        val scaleAdj = ((x.precision() - x.scale()) / 2)
        var guess = BigDecimal.ONE.movePointRight(scaleAdj)
        if (guess.compareTo(BigDecimal.ZERO) == 0) guess = BigDecimal.ONE
        // Refine double guess if in double range
        val d = x.toDouble()
        if (d.isFinite() && d > 0.0) {
            guess = BigDecimal.valueOf(kotlin.math.sqrt(d))
        }
        val eps = BigDecimal("1e-39")
        for (i in 0 until 80) {
            val next = guess.add(x.divide(guess, MC_40), MC_40).multiply(HALF, MC_40)
            if (next.subtract(guess, MC_40).abs() <= eps.multiply(next.abs().max(BigDecimal.ONE), MC_40)) {
                return next
            }
            guess = next
        }
        return guess
    }

    fun cbrt(x: BigDecimal): BigDecimal {
        val cmp = x.compareTo(BigDecimal.ZERO)
        if (cmp == 0) return BigDecimal.ZERO
        val sign = if (cmp < 0) -1 else 1
        val absX = x.abs()
        val res = cbrt40(absX).round(MC_34).stripTrailingZerosPreserveZero()
        return if (sign < 0) res.negate() else res
    }

    private fun cbrt40(x: BigDecimal): BigDecimal {
        val d = x.toDouble()
        var guess = if (d.isFinite() && d > 0.0) {
            BigDecimal.valueOf(Math.cbrt(d))
        } else {
            val scaleAdj = ((x.precision() - x.scale()) / 3)
            BigDecimal.ONE.movePointRight(scaleAdj).max(BigDecimal.ONE)
        }
        val eps = BigDecimal("1e-39")
        for (i in 0 until 80) {
            val g2 = guess.multiply(guess, MC_40)
            val next = TWO.multiply(guess, MC_40).add(x.divide(g2, MC_40), MC_40).divide(THREE, MC_40)
            if (next.subtract(guess, MC_40).abs() <= eps.multiply(next.abs().max(BigDecimal.ONE), MC_40)) {
                return next
            }
            guess = next
        }
        return guess
    }

    fun exp(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
        if (x > BigDecimal("710")) throw CalcException(CalcError.Overflow)
        if (x < BigDecimal("-710")) {
            return BigDecimal("1e-309")
        }
        val res = exp40(x)
        if (res.abs() > MAX_MAGNITUDE) throw CalcException(CalcError.Overflow)
        return res.round(MC_34).stripTrailingZerosPreserveZero()
    }

    internal fun exp40(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
        // Reduce x = k * ln(2) + r where |r| <= ln(2)/2
        val k = x.divide(LN2_40, 0, RoundingMode.HALF_EVEN).toInt()
        val r = x.subtract(LN2_40.multiply(BigDecimal.valueOf(k.toLong()), MC_40), MC_40)

        var sum = BigDecimal.ONE
        var term = BigDecimal.ONE
        val eps = BigDecimal("1e-41")
        for (n in 1..120) {
            term = term.multiply(r, MC_40).divide(BigDecimal.valueOf(n.toLong()), MC_40)
            sum = sum.add(term, MC_40)
            if (term.abs() < eps) break
        }

        val scaleFactor = if (k >= 0) {
            BigDecimal(BigInteger.ONE.shiftLeft(k))
        } else {
            BigDecimal.ONE.divide(BigDecimal(BigInteger.ONE.shiftLeft(-k)), MC_40)
        }
        return sum.multiply(scaleFactor, MC_40)
    }

    fun ln(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) <= 0) throw CalcException(CalcError.LogPositive)
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        return ln40(x).round(MC_34).stripTrailingZerosPreserveZero()
    }

    internal fun ln40(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        // Reduce x = m * 10^p where m in [1, 10), then refine with powers of 2 so m in [0.75, 1.5]
        val scaleDiff = x.precision() - x.scale() - 1
        var m = x.movePointLeft(scaleDiff)
        var pow10 = scaleDiff
        var pow2 = 0
        val upper = BigDecimal("1.4")
        val lower = BigDecimal("0.7")
        while (m > upper) {
            m = m.multiply(HALF, MC_40)
            pow2++
        }
        while (m < lower) {
            m = m.multiply(TWO, MC_40)
            pow2--
        }

        // atanh series: ln(m) = 2 * sum_{n=0} y^(2n+1) / (2n+1), y = (m-1)/(m+1)
        val y = m.subtract(BigDecimal.ONE, MC_40).divide(m.add(BigDecimal.ONE, MC_40), MC_40)
        val y2 = y.multiply(y, MC_40)
        var term = y
        var sum = y
        val eps = BigDecimal("1e-41")
        for (n in 1..150) {
            term = term.multiply(y2, MC_40)
            val addend = term.divide(BigDecimal.valueOf((2 * n + 1).toLong()), MC_40)
            sum = sum.add(addend, MC_40)
            if (addend.abs() < eps) break
        }
        var result = sum.multiply(TWO, MC_40)
        if (pow2 != 0) {
            result = result.add(LN2_40.multiply(BigDecimal.valueOf(pow2.toLong()), MC_40), MC_40)
        }
        if (pow10 != 0) {
            result = result.add(LN10_40.multiply(BigDecimal.valueOf(pow10.toLong()), MC_40), MC_40)
        }
        return result
    }

    fun log10(x: BigDecimal): BigDecimal {
        if (x.compareTo(BigDecimal.ZERO) <= 0) throw CalcException(CalcError.LogPositive)
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        // Exact integer power of 10 fast check
        val stripped = x.stripTrailingZeros()
        if (stripped.unscaledValue() == BigInteger.ONE) {
            return BigDecimal.valueOf((-stripped.scale()).toLong())
        }
        return ln40(x).divide(LN10_40, MC_40).round(MC_34).stripTrailingZerosPreserveZero()
    }

    fun pow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        val baseZero = base.compareTo(BigDecimal.ZERO) == 0
        val expZero = exponent.compareTo(BigDecimal.ZERO) == 0
        if (baseZero && expZero) return BigDecimal.ONE // Spec 4.6: 0^0 = 1
        if (baseZero) {
            if (exponent < BigDecimal.ZERO) throw CalcException(CalcError.DivisionByZero)
            return BigDecimal.ZERO
        }
        if (expZero) return BigDecimal.ONE
        if (base.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE

        val strippedExp = exponent.stripTrailingZeros()
        if (strippedExp.scale() <= 0) {
            // Integer exponent
            val intExp = try {
                strippedExp.intValueExact()
            } catch (_: ArithmeticException) {
                if (base.abs() > BigDecimal.ONE && strippedExp > BigDecimal.ZERO) {
                    throw CalcException(CalcError.Overflow)
                }
                if (base.abs() < BigDecimal.ONE && strippedExp < BigDecimal.ZERO) {
                    throw CalcException(CalcError.Overflow)
                }
                if (base.abs() > BigDecimal.ONE && strippedExp < BigDecimal.ZERO) {
                    return BigDecimal("1e-309")
                }
                if (base.abs() < BigDecimal.ONE && strippedExp > BigDecimal.ZERO) {
                    return BigDecimal("1e-309")
                }
                throw CalcException(CalcError.Overflow)
            }
            return intPow(base, intExp)
        }

        if (base < BigDecimal.ZERO) {
            throw CalcException(CalcError.NotARealNumber)
        }
        val product = exponent.multiply(ln40(base), MC_40)
        if (product > BigDecimal("710")) throw CalcException(CalcError.Overflow)
        if (product < BigDecimal("-710")) return BigDecimal("1e-309")
        val res = exp40(product)
        if (res.abs() > MAX_MAGNITUDE) throw CalcException(CalcError.Overflow)
        return res.round(MC_34).stripTrailingZerosPreserveZero()
    }

    private fun intPow(base: BigDecimal, exp: Int): BigDecimal {
        if (exp == 0) return BigDecimal.ONE
        val neg = exp < 0
        var n = if (neg) -exp.toLong() else exp.toLong()
        var b = base
        var res = BigDecimal.ONE
        while (n > 0) {
            if ((n and 1L) == 1L) {
                res = res.multiply(b, MC_40)
                if (res.abs() > BigDecimal("1e620")) {
                    if (!neg) throw CalcException(CalcError.Overflow)
                    return BigDecimal("1e-309")
                }
            }
            n = n shr 1
            if (n > 0) {
                b = b.multiply(b, MC_40)
                if (b.abs() > BigDecimal("1e620")) {
                    if (!neg) throw CalcException(CalcError.Overflow)
                    return BigDecimal("1e-309")
                }
            }
        }
        val finalVal = if (neg) BigDecimal.ONE.divide(res, MC_40) else res
        if (finalVal.abs() > MAX_MAGNITUDE) throw CalcException(CalcError.Overflow)
        return finalVal.round(MC_34).stripTrailingZerosPreserveZero()
    }

    fun sin(x: BigDecimal, mode: AngleMode): BigDecimal {
        if (mode == AngleMode.DEG) {
            val deg = normalizeDegrees(x)
            if (deg.compareTo(BigDecimal.ZERO) == 0 || deg.compareTo(DEG_180) == 0) return BigDecimal.ZERO
            if (deg.compareTo(DEG_90) == 0) return BigDecimal.ONE
            if (deg.compareTo(BigDecimal("270")) == 0) return BigDecimal.ONE.negate()
            if (deg.compareTo(BigDecimal("30")) == 0 || deg.compareTo(BigDecimal("150")) == 0) return HALF
            if (deg.compareTo(BigDecimal("210")) == 0 || deg.compareTo(BigDecimal("330")) == 0) return HALF.negate()
            val rad = degToRad40(deg)
            return sinRad40(rad).round(MC_34).stripTrailingZerosPreserveZero()
        }
        val res = sinRad40(x).round(MC_34)
        return if (res.abs() < ZERO_TOLERANCE) BigDecimal.ZERO else res.stripTrailingZerosPreserveZero()
    }

    fun cos(x: BigDecimal, mode: AngleMode): BigDecimal {
        if (mode == AngleMode.DEG) {
            val deg = normalizeDegrees(x)
            if (deg.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
            if (deg.compareTo(DEG_180) == 0) return BigDecimal.ONE.negate()
            if (deg.compareTo(DEG_90) == 0 || deg.compareTo(BigDecimal("270")) == 0) return BigDecimal.ZERO
            if (deg.compareTo(BigDecimal("60")) == 0 || deg.compareTo(BigDecimal("300")) == 0) return HALF
            if (deg.compareTo(BigDecimal("120")) == 0 || deg.compareTo(BigDecimal("240")) == 0) return HALF.negate()
            val rad = degToRad40(deg)
            return cosRad40(rad).round(MC_34).stripTrailingZerosPreserveZero()
        }
        val res = cosRad40(x).round(MC_34)
        return if (res.abs() < ZERO_TOLERANCE) BigDecimal.ZERO else res.stripTrailingZerosPreserveZero()
    }

    fun tan(x: BigDecimal, mode: AngleMode): BigDecimal {
        if (mode == AngleMode.DEG) {
            val deg = normalizeDegrees(x)
            if (deg.compareTo(DEG_90) == 0 || deg.compareTo(BigDecimal("270")) == 0) {
                throw CalcException(CalcError.TanUndefined)
            }
            if (deg.compareTo(BigDecimal.ZERO) == 0 || deg.compareTo(DEG_180) == 0) return BigDecimal.ZERO
            if (deg.compareTo(BigDecimal("45")) == 0 || deg.compareTo(BigDecimal("225")) == 0) return BigDecimal.ONE
            if (deg.compareTo(BigDecimal("135")) == 0 || deg.compareTo(BigDecimal("315")) == 0) return BigDecimal.ONE.negate()
            val rad = degToRad40(deg)
            val s = sinRad40(rad)
            val c = cosRad40(rad)
            if (c.abs() < ZERO_TOLERANCE) throw CalcException(CalcError.TanUndefined)
            return s.divide(c, MC_40).round(MC_34).stripTrailingZerosPreserveZero()
        }
        val s = sinRad40(x)
        val c = cosRad40(x)
        if (c.abs() < ZERO_TOLERANCE) throw CalcException(CalcError.TanUndefined)
        val res = s.divide(c, MC_40).round(MC_34)
        return if (res.abs() < ZERO_TOLERANCE) BigDecimal.ZERO else res.stripTrailingZerosPreserveZero()
    }

    fun factorial(x: BigDecimal): BigDecimal {
        val stripped = x.stripTrailingZeros()
        if (stripped.scale() > 0) throw CalcException(CalcError.FactorialDomain)
        val n = try {
            stripped.intValueExact()
        } catch (_: ArithmeticException) {
            throw CalcException(CalcError.FactorialDomain)
        }
        if (n < 0 || n > 170) throw CalcException(CalcError.FactorialDomain)
        var acc = BigDecimal.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigDecimal.valueOf(i.toLong()), MC_40)
        }
        return checkRange(acc).value
    }

    private fun normalizeDegrees(deg: BigDecimal): BigDecimal {
        var rem = deg.remainder(DEG_360, MC_40)
        if (rem < BigDecimal.ZERO) rem = rem.add(DEG_360, MC_40)
        return rem.stripTrailingZerosPreserveZero()
    }

    private fun degToRad40(deg: BigDecimal): BigDecimal {
        return deg.multiply(PI_40, MC_40).divide(DEG_180, MC_40)
    }

    private fun reduceRad(x: BigDecimal): BigDecimal {
        val twoPi = TWO.multiply(PI_40, MC_40)
        var r = x.remainder(twoPi, MC_40)
        if (r > PI_40) r = r.subtract(twoPi, MC_40)
        if (r < PI_40.negate()) r = r.add(twoPi, MC_40)
        return r
    }

    private fun sinRad40(x: BigDecimal): BigDecimal {
        var r = reduceRad(x)
        val halfPi = PI_40.multiply(HALF, MC_40)
        if (r > halfPi) r = PI_40.subtract(r, MC_40)
        if (r < halfPi.negate()) r = PI_40.negate().subtract(r, MC_40)

        val r2 = r.multiply(r, MC_40)
        var term = r
        var sum = r
        val eps = BigDecimal("1e-41")
        for (n in 1..40) {
            val denom = BigDecimal.valueOf((2L * n) * (2L * n + 1L))
            term = term.multiply(r2, MC_40).negate().divide(denom, MC_40)
            sum = sum.add(term, MC_40)
            if (term.abs() < eps) break
        }
        return sum
    }

    private fun cosRad40(x: BigDecimal): BigDecimal {
        var r = reduceRad(x)
        val halfPi = PI_40.multiply(HALF, MC_40)
        var sign = 1
        if (r > halfPi) {
            r = PI_40.subtract(r, MC_40)
            sign = -1
        } else if (r < halfPi.negate()) {
            r = PI_40.negate().subtract(r, MC_40)
            sign = -1
        }

        val r2 = r.multiply(r, MC_40)
        var term = BigDecimal.ONE
        var sum = BigDecimal.ONE
        val eps = BigDecimal("1e-41")
        for (n in 1..40) {
            val denom = BigDecimal.valueOf((2L * n - 1L) * (2L * n))
            term = term.multiply(r2, MC_40).negate().divide(denom, MC_40)
            sum = sum.add(term, MC_40)
            if (term.abs() < eps) break
        }
        return if (sign < 0) sum.negate() else sum
    }
}

fun BigDecimal.stripTrailingZerosPreserveZero(): BigDecimal {
    return if (this.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else this.stripTrailingZeros()
}
