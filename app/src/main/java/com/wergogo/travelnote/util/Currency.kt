package com.wergogo.travelnote.util

/** A currency the trip form offers. Trips store [code] (ISO 4217), as they always have. */
data class CurrencyOption(val code: String, val symbol: String, val name: String)

/**
 * Common travel currencies, most used first. Every dollar shows a plain "$" (the app is mostly
 * used in Canada, where "C$" on every amount is noise): a trip has one currency, and the picker
 * names it by its code.
 */
val CURRENCIES: List<CurrencyOption> = listOf(
    CurrencyOption("USD", "$", "US Dollar"),
    CurrencyOption("EUR", "€", "Euro"),
    CurrencyOption("GBP", "£", "British Pound"),
    CurrencyOption("JPY", "¥", "Japanese Yen"),
    CurrencyOption("CNY", "¥", "Chinese Yuan"),
    CurrencyOption("KRW", "₩", "South Korean Won"),
    CurrencyOption("CAD", "$", "Canadian Dollar"),
    CurrencyOption("AUD", "$", "Australian Dollar"),
    CurrencyOption("HKD", "$", "Hong Kong Dollar"),
    CurrencyOption("TWD", "$", "New Taiwan Dollar"),
    CurrencyOption("SGD", "$", "Singapore Dollar"),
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

/**
 * What goes before an amount being typed, the way [formatMoney] prints it: "$", "€", "C$", or the
 * code and a space for a currency whose symbol is its code ("CHF "). A trip's currency typed as a
 * bare symbol before 1.0.3 ("$") is that symbol; other stored text comes first, with a space.
 */
fun currencyPrefix(currency: String): String {
    val text = currency.trim()
    val option = currencyOption(text)
    if (option != null) return if (option.symbol == option.code) "${option.code} " else option.symbol
    if (text.isEmpty()) return ""
    return bareSymbol(text) ?: "$text "
}

// A dollar typed with its country letters before 1.0.3: "C$", "CA$", "US$", "NT$".
private val TYPED_DOLLAR = Regex("""[A-Za-z]{1,3}\$""")

/**
 * A trip's currency typed as a bare symbol before the picker existed, as the symbol it shows: a
 * listed symbol that isn't also a code ("$", "€", but not "CHF"). Any dollar reads as "$", like
 * the listed dollars. Null for anything else.
 */
fun bareSymbol(typed: String): String? {
    val text = typed.trim()
    if (text.matches(TYPED_DOLLAR)) return "$"
    return CURRENCIES.firstOrNull { it.symbol != it.code && it.symbol == text }?.symbol
}
