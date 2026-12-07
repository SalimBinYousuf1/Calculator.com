package com.example.core.currency

import com.example.core.math.BigDecimalMath
import com.example.core.math.stripTrailingZerosPreserveZero
import java.math.BigDecimal
import java.math.RoundingMode

data class CurrencyInfo(
    val code: String,
    val name: String,
    val rateToBase: BigDecimal,
    val base: String,
    val fetchedAt: Long,
    val source: String,
    val isBuiltIn: Boolean = false
)

object RateRules {
    private val ZERO_DECIMAL_CURRENCIES = setOf(
        "BIF", "CLP", "DJF", "GNF", "ISK", "JPY", "KMF", "KRW",
        "PYG", "RWF", "UGX", "VND", "VUV", "XAF", "XOF", "XPF"
    )
    private val THREE_DECIMAL_CURRENCIES = setOf(
        "BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND"
    )

    val POPULAR_CODES = listOf("USD", "EUR", "GBP", "AED", "SAR", "INR", "JPY", "CAD", "AUD", "CHF")

    fun minorUnits(code: String): Int = when (code.uppercase()) {
        in ZERO_DECIMAL_CURRENCIES -> 0
        in THREE_DECIMAL_CURRENCIES -> 3
        else -> 2
    }

    fun roundForDisplay(amount: BigDecimal, code: String): BigDecimal {
        return amount.setScale(minorUnits(code), RoundingMode.HALF_EVEN)
    }
}

object CrossRate {
    /**
     * Converts [amount] from [fromRateToBase] to [toRateToBase].
     * Cross rate formula: amount * (rate to target) / (rate to source).
     */
    fun convert(
        amount: BigDecimal,
        fromRateToBase: BigDecimal,
        toRateToBase: BigDecimal
    ): BigDecimal {
        if (fromRateToBase.compareTo(BigDecimal.ZERO) <= 0 || toRateToBase.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO
        }
        return amount
            .multiply(toRateToBase, BigDecimalMath.MC_40)
            .divide(fromRateToBase, BigDecimalMath.MC_34)
            .stripTrailingZerosPreserveZero()
    }

    fun unitRate(fromRateToBase: BigDecimal, toRateToBase: BigDecimal): BigDecimal {
        if (fromRateToBase.compareTo(BigDecimal.ZERO) <= 0 || toRateToBase.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO
        }
        return toRateToBase.divide(fromRateToBase, BigDecimalMath.MC_34).stripTrailingZerosPreserveZero()
    }
}
