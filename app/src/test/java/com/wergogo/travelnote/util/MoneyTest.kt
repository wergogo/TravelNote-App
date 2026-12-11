package com.wergogo.travelnote.util

import com.wergogo.travelnote.DefaultLocaleRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class MoneyTest {
    @get:Rule val localeRule = DefaultLocaleRule()

    // ── parseAmount ──────────────────────────────────────────────────────────

    @Test
    fun `plain numbers and decimal points parse as usual`() {
        assertEquals(12.5, parseAmount("12.50")!!, 0.0)
        assertEquals(1500.0, parseAmount("1500")!!, 0.0)
        assertEquals(0.5, parseAmount(".5")!!, 0.0)
        assertEquals(42.0, parseAmount(" 42 ")!!, 0.0)
    }

    @Test
    fun `a comma followed by one or two final digits is the decimal separator`() {
        assertEquals(12.5, parseAmount("12,50")!!, 0.0)
        assertEquals(7.5, parseAmount("7,5")!!, 0.0)
        assertEquals(1500.25, parseAmount("1.500,25")!!, 0.0)
    }

    @Test
    fun `other commas are thousands separators`() {
        assertEquals(1500.0, parseAmount("1,500")!!, 0.0)
        assertEquals(1500.25, parseAmount("1,500.25")!!, 0.0)
        assertEquals(1234567.0, parseAmount("1,234,567")!!, 0.0)
    }

    @Test
    fun `the result does not depend on the device locale`() {
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        assertEquals(12.5, parseAmount("12,50")!!, 0.0)
        assertEquals(1500.0, parseAmount("1,500")!!, 0.0)
        assertEquals(1500.25, parseAmount("1,500.25")!!, 0.0)
    }

    @Test
    fun `text that is not a plain amount is rejected`() {
        listOf("", "   ", "abc", "1,5000", "12,5,0", "1,50,000", "-5", "1e3", "NaN", "Infinity", "1.2.3", ",5")
            .forEach { input -> assertNull("\"$input\" should be rejected", parseAmount(input)) }
    }

    // ── amountInputText ──────────────────────────────────────────────────────

    @Test
    fun `stored amounts are shown as plain text the parser accepts`() {
        assertEquals("320", amountInputText(320.0))
        assertEquals("18.75", amountInputText(18.75))
        assertEquals("10000000", amountInputText(1.0E7))   // Double.toString would give "1.0E7"
        assertEquals("0", amountInputText(0.0))
        for (value in listOf(320.0, 18.75, 1.0E7, 0.0, 1500.5)) {
            assertEquals(value, parseAmount(amountInputText(value))!!, 0.0)
        }
    }

    // ── formatMoney ──────────────────────────────────────────────────────────

    @Test
    fun `listed currencies show their symbol with grouped digits`() {
        assertEquals("$1,200.00", formatMoney("USD", 1200.0))
        assertEquals("€38.50", formatMoney("EUR", 38.5))
        assertEquals("$1,234,567.89", formatMoney("CAD", 1234567.89))
    }

    @Test
    fun `every dollar reads as a plain $, also one typed with its letters before 1_0_3`() {
        for (code in listOf("USD", "CAD", "AUD", "HKD", "TWD", "SGD")) {
            assertEquals(code, "$12.50", formatMoney(code, 12.5))
        }
        assertEquals("$12.50", formatMoney("C$", 12.5))
        assertEquals("$12.50", formatMoney(" us$ ", 12.5))
        assertEquals("MX$12.50", formatMoney("MXN", 12.5))
    }

    @Test
    fun `currencies without minor units show no decimals`() {
        assertEquals("¥1,200", formatMoney("JPY", 1200.0))
        assertEquals("₩15,000", formatMoney("KRW", 14999.6))
    }

    @Test
    fun `a symbol that is the code itself is followed by a space`() {
        assertEquals("CHF 12.00", formatMoney("CHF", 12.0))
    }

    @Test
    fun `codes are matched ignoring case and spaces`() {
        assertEquals("$5.00", formatMoney(" usd ", 5.0))
    }

    @Test
    fun `amounts round half up`() {
        assertEquals("$0.13", formatMoney("USD", 0.125))
        assertEquals("¥3", formatMoney("JPY", 2.5))
    }

    @Test
    fun `negative amounts put the sign before the symbol`() {
        assertEquals("-$5.00", formatMoney("USD", -5.0))
        assertEquals("$0.00", formatMoney("USD", -0.001))   // no "-" on a zero
    }

    @Test
    fun `a currency typed as a symbol before the picker reads like one`() {
        assertEquals("$885.00", formatMoney("$", 885.0))
        assertEquals("€38.50", formatMoney(" € ", 38.5))
        assertEquals("-$5.00", formatMoney("$", -5.0))
    }

    @Test
    fun `unlisted currency text is shown before the amount`() {
        assertEquals("Yen 1,234.50", formatMoney("Yen", 1234.5))
        assertEquals("%x 12.50", formatMoney("%x", 12.5))   // a percent sign is not a format code
    }

    @Test
    fun `formatting does not depend on the device locale`() {
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        assertEquals("€1,234.50", formatMoney("EUR", 1234.5))
    }
}
