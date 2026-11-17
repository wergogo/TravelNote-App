package com.wergogo.travelnote.util

/** A currency the trip form offers. Trips store [code] (ISO 4217), as they always have. */
data class CurrencyOption(val code: String, val symbol: String, val name: String)

/** Common travel currencies, most used first. */
val CURRENCIES: List<CurrencyOption> = listOf(
    CurrencyOption("USD", "$", "US Dollar"),
    CurrencyOption("EUR", "€", "Euro"),
    CurrencyOption("GBP", "£", "British Pound"),
    CurrencyOption("JPY", "¥", "Japanese Yen"),
    CurrencyOption("CNY", "¥", "Chinese Yuan"),
    CurrencyOption("KRW", "₩", "South Korean Won"),
    CurrencyOption("CAD", "C$", "Canadian Dollar"),
    CurrencyOption("AUD", "A$", "Australian Dollar"),
    CurrencyOption("HKD", "HK$", "Hong Kong Dollar"),
    CurrencyOption("TWD", "NT$", "New Taiwan Dollar"),
    CurrencyOption("SGD", "S$", "Singapore Dollar"),
    CurrencyOption("THB", "฿", "Thai Baht"),
    CurrencyOption("VND", "₫", "Vietnamese Dong"),
    CurrencyOption("INR", "₹", "Indian Rupee"),
    CurrencyOption("MXN", "MX$", "Mexican Peso"),
    CurrencyOption("CHF", "CHF", "Swiss Franc")
)

/** The listed currency for [code], ignoring case and spaces; null for anything else. */
fun currencyOption(code: String): CurrencyOption? {
    val normalized = code.trim().uppercase()
    return CURRENCIES.firstOrNull { it.code == normalized }
}

/** "$ USD" for listed currencies (just "CHF" when the symbol is the code); other text as stored. */
fun currencyLabel(code: String): String {
    val option = currencyOption(code) ?: return code
    return if (option.symbol == option.code) option.code else "${option.symbol} ${option.code}"
}

/**
 * Picker choices for a trip whose currency is [current]. Trips from before 1.0.3 may hold a typed
 * value that isn't listed; it's offered first so editing the trip doesn't silently change it.
 */
fun currencyChoices(current: String): List<CurrencyOption> {
    if (current.isBlank() || currencyOption(current) != null) return CURRENCIES
    return listOf(CurrencyOption(current, current, "Current currency")) + CURRENCIES
}
