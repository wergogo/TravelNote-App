package com.wergogo.travelnote.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyTest {

    @Test
    fun `common travel currencies are offered with their symbols`() {
        assertEquals("$", currencyOption("USD")!!.symbol)
        assertEquals("€", currencyOption("EUR")!!.symbol)
        assertEquals("£", currencyOption("GBP")!!.symbol)
        assertEquals("¥", currencyOption("JPY")!!.symbol)
        assertEquals("¥", currencyOption("CNY")!!.symbol)
        assertEquals("₩", currencyOption("KRW")!!.symbol)
    }

    @Test
    fun `codes are matched regardless of case and surrounding spaces`() {
        assertEquals("USD", currencyOption(" usd ")!!.code)
    }

    @Test
    fun `a money field starts with the currency, as amounts print`() {
        assertEquals("$", currencyPrefix("USD"))
        assertEquals("€", currencyPrefix(" eur "))
        assertEquals("$", currencyPrefix("CAD"))
        assertEquals("$", currencyPrefix("C$"))
        assertEquals("CHF ", currencyPrefix("CHF"))
        assertEquals("$", currencyPrefix("$"))
        assertEquals("Yen ", currencyPrefix("Yen"))
        assertEquals("", currencyPrefix(""))
        // The same as formatMoney puts before the digits.
        for (code in listOf("USD", "EUR", "CHF", "$", "Yen")) {
            assertEquals(formatMoney(code, 12.0).removeSuffix("12.00"), currencyPrefix(code))
        }
    }

    @Test
    fun `each currency is offered once`() {
        assertEquals(CURRENCIES.size, CURRENCIES.map { it.code }.toSet().size)
    }

    @Test
    fun `the label shows symbol and code`() {
        assertEquals("$ USD", currencyLabel("USD"))
        assertEquals("€ EUR", currencyLabel("eur"))
    }

    @Test
    fun `the label is just the code when the symbol is the code`() {
        assertEquals("CHF", currencyLabel("CHF"))
    }

    @Test
    fun `a currency typed in an older version is kept as written`() {
        assertNull(currencyOption("RMB"))
        assertEquals("RMB", currencyLabel("RMB"))
    }

    @Test
    fun `choices for a listed currency are the standard list`() {
        assertEquals(CURRENCIES, currencyChoices("usd"))
    }

    @Test
    fun `choices for an older custom currency put it first so editing doesn't change it`() {
        val choices = currencyChoices("RMB")

        assertEquals("RMB", choices.first().code)
        assertEquals(CURRENCIES, choices.drop(1))
    }
}
