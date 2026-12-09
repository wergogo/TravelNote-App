package com.wergogo.travelnote.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

// "12,50", "1.500,25": optional dot thousands groups, then a comma and one or two decimals.
private val DECIMAL_COMMA = Regex("""(\d{1,3}(?:\.\d{3})+|\d+),(\d{1,2})""")

// "1500", "1,500.25", ".5": optional comma thousands groups, then an optional decimal point.
private val DECIMAL_POINT = Regex("""(\d{1,3}(?:,\d{3})+|\d*)(?:\.(\d*))?""")

/**
 * Parses an amount typed by the user, the same way whatever the device language:
 * - a comma followed by exactly one or two final digits is the decimal separator ("12,50" → 12.5),
 * - any other comma separates thousands ("1,500" → 1500.0, "1,500.25" → 1500.25).
 *
 * Returns null for anything else (signs, exponents, "NaN", misplaced separators), so callers can
 * show a validation error instead of silently saving 0.
 */
fun parseAmount(raw: String): Double? {
    val text = raw.trim()
    DECIMAL_COMMA.matchEntire(text)?.let { match ->
        val whole = match.groupValues[1].replace(".", "")
        return "$whole.${match.groupValues[2]}".toDouble()
    }
    val match = DECIMAL_POINT.matchEntire(text) ?: return null
    val whole = match.groupValues[1].replace(",", "")
    val fraction = match.groupValues[2]
    if (whole.isEmpty() && fraction.isEmpty()) return null
    return "${whole.ifEmpty { "0" }}.${fraction.ifEmpty { "0" }}".toDouble()
}

/** A stored amount as plain input text that [parseAmount] accepts: "320", "18.75", never "1.0E7". */
fun amountInputText(value: Double): String =
    BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

/**
 * An amount for display: "$1,200.00", "¥1,200", "CHF 12.00". Listed currencies show their symbol
 * and their own number of decimals. A trip whose currency was typed as a bare symbol before the
 * picker existed ("$") reads the same way, with two decimals. Other stored text is shown before
 * the amount ("Yen 1,234.50").
 * Grouping and the decimal point don't depend on the device locale, matching [parseAmount]. The
 * currency is user text, so it's never used as part of a format pattern.
 */
fun formatMoney(currency: String, amount: Double): String {
    val option = currencyOption(currency)
    // "$" alone: a listed symbol that isn't also a code (so not "CHF").
    val bareSymbol = if (option == null) {
        CURRENCIES.firstOrNull { it.symbol != it.code && it.symbol == currency.trim() }?.symbol
    } else null
    val digits = groupedDigits(abs(amount), option?.let { minorDigits(it.code) } ?: 2)
    val sign = if (amount < 0 && digits.any { it in '1'..'9' }) "-" else ""
    return when {
        bareSymbol != null -> "$sign$bareSymbol$digits"
        option == null -> "$sign$currency $digits"
        option.symbol == option.code -> "$sign${option.symbol} $digits"
        else -> "$sign${option.symbol}$digits"
    }
}

/** Decimals the currency uses: 2 for USD, 0 for JPY and KRW. */
private fun minorDigits(code: String): Int =
    runCatching { java.util.Currency.getInstance(code).defaultFractionDigits }
        .getOrDefault(2)
        .coerceAtLeast(0)

/** "1,234.50" with [decimals] places, rounded half up. BigDecimal keeps 0.125 exact. */
private fun groupedDigits(value: Double, decimals: Int): String {
    val pattern = if (decimals == 0) "#,##0" else "#,##0." + "0".repeat(decimals)
    val format = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
    format.roundingMode = RoundingMode.HALF_UP
    return format.format(BigDecimal.valueOf(value))
}
