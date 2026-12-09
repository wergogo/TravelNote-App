package com.wergogo.travelnote.util

import com.wergogo.travelnote.DefaultLocaleRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class DateLabelsTest {
    @get:Rule val localeRule = DefaultLocaleRule()   // Locale.US

    @Test
    fun `a day is shown as month and day`() {
        assertEquals("07/28", dayLabel("2026-07-28"))
        assertEquals("01/05", dayLabel("2027-01-05"))
    }

    @Test
    fun `an unreadable day is shown as stored`() {
        assertEquals("someday", dayLabel("someday"))
    }

    @Test
    fun `a trip's range is shown with short month names`() {
        assertEquals("Jul 28 – Aug 13", tripDateRangeLabel("2026-07-28", "2026-08-13"))
    }

    @Test
    fun `an unreadable range is shown as stored`() {
        assertEquals("? – 2026-08-13", tripDateRangeLabel("?", "2026-08-13"))
    }

    @Test
    fun `a day's weekday is its short English name, whatever the device language`() {
        assertEquals("Tue", weekdayLabel("2026-07-28"))
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        assertEquals("Wed", weekdayLabel("2026-07-29"))
    }

    @Test
    fun `an unreadable day has no weekday`() {
        assertEquals("", weekdayLabel("someday"))
    }
}

class TripDatesErrorTest {
    @Test
    fun `a valid range has no error`() {
        assertNull(tripDatesError("2025-03-01", "2025-03-03"))
        assertNull(tripDatesError("2025-03-01", "2025-03-01"))
    }

    @Test
    fun `missing, reversed and malformed dates are reported`() {
        assertEquals("Dates are required", tripDatesError("", "2025-03-01"))
        assertEquals("End date cannot be before start date", tripDatesError("2025-03-05", "2025-03-01"))
        assertEquals("Invalid date format", tripDatesError("03/01/2025", "2025-03-03"))
    }
}

class GenerateDateKeysTest {
    @Test
    fun `normal range includes both ends`() {
        assertEquals(
            listOf("2025-03-01", "2025-03-02", "2025-03-03"),
            generateDateKeys("2025-03-01", "2025-03-03")
        )
    }

    @Test
    fun `single day range returns that day`() {
        assertEquals(listOf("2025-03-01"), generateDateKeys("2025-03-01", "2025-03-01"))
    }

    @Test
    fun `end before start returns empty list`() {
        assertTrue(generateDateKeys("2025-03-05", "2025-03-01").isEmpty())
    }

    @Test
    fun `bad input returns empty list`() {
        assertTrue(generateDateKeys("", "").isEmpty())
        assertTrue(generateDateKeys("not-a-date", "2025-03-01").isEmpty())
        assertTrue(generateDateKeys("2025-03-01", "2025-13-45").isEmpty())
        assertTrue(generateDateKeys("03/01/2025", "03/03/2025").isEmpty())
    }

    @Test
    fun `range crossing a month boundary in a leap year includes the 29th`() {
        assertEquals(
            listOf("2024-02-28", "2024-02-29", "2024-03-01"),
            generateDateKeys("2024-02-28", "2024-03-01")
        )
    }

    @Test
    fun `range crossing a year boundary is contiguous`() {
        assertEquals(
            listOf("2024-12-31", "2025-01-01"),
            generateDateKeys("2024-12-31", "2025-01-01")
        )
    }
}
