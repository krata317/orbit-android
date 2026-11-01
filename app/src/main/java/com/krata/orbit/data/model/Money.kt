package com.krata.orbit.data.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Monetary value stored in **minor units** (paise for INR) to avoid the rounding drift that comes
 * with accumulating [Double] amounts. All budget maths in Orbit operates on this type.
 */
@JvmInline
value class Money(val minor: Long) : Comparable<Money> {

    val isNegative: Boolean get() = minor < 0L

    /** Value in major units. Only use for presentation, never for arithmetic. */
    val major: Double get() = minor / 100.0

    operator fun plus(other: Money) = Money(minor + other.minor)
    operator fun minus(other: Money) = Money(minor - other.minor)

    override fun compareTo(other: Money): Int = minor.compareTo(other.minor)

    override fun toString(): String = MoneyFormat.format(this)

    companion object {
        val Zero = Money(0)

        fun ofMajor(value: Double): Money =
            Money(BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong())

        /** Parses user input such as `1200`, `1,200.5` or `₹ 1200.50`. Returns null when invalid. */
        fun parse(input: String): Money? {
            val cleaned = input.trim().replace(",", "").removePrefix("₹").trim()
            if (cleaned.isEmpty()) return null
            val decimal = cleaned.toBigDecimalOrNull() ?: return null
            if (decimal.signum() < 0) return null
            if (decimal.scale() > 2) {
                // Reject more precision than the currency supports instead of silently truncating.
                return null
            }
            return Money(decimal.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong())
        }
    }
}

object MoneyFormat {

    private val locale: Locale = Locale.forLanguageTag("en-IN")

    private val plain: NumberFormat = NumberFormat.getNumberInstance(locale).apply {
        // Currency is always shown with two decimals unless the amount is a whole number.
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    private val whole: NumberFormat = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }

    /** Compact currency text, for example "₹1,240" or "₹1,240.50". */
    fun format(money: Money): String {
        val absolute = if (money.isNegative) Money(-money.minor) else money
        val text = if (absolute.minor % 100L == 0L) {
            whole.format(absolute.major)
        } else {
            plain.format(absolute.major)
        }
        val sign = if (money.isNegative) "-" else ""
        return "$sign₹$text"
    }
}
