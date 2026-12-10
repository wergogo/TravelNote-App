package com.wergogo.travelnote.util

import com.wergogo.travelnote.DefaultLocaleRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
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

class TripPhaseTest {
    @get:Rule val localeRule = DefaultLocaleRule()   // Locale.US

    private val start = "2026-06-16"
    private val end = "2026-06-27"

    @Test
    fun `before the trip it counts the days to go`() {
        assertEquals(TripPhase.Before(7), tripPhase(start, end, LocalDate.of(2026, 6, 9)))
        assertEquals("Starts in 7 days", tripPhaseLabel(TripPhase.Before(7)))
        assertEquals("Starts tomorrow", tripPhaseLabel(TripPhase.Before(1)))
    }

    @Test
    fun `during the trip it numbers the day`() {
        assertEquals(TripPhase.During(1, 12), tripPhase(start, end, LocalDate.of(2026, 6, 16)))
        assertEquals(TripPhase.During(5, 12), tripPhase(start, end, LocalDate.of(2026, 6, 20)))
        assertEquals(TripPhase.During(12, 12), tripPhase(start, end, LocalDate.of(2026, 6, 27)))
        assertEquals("Day 5 of 12", tripPhaseLabel(TripPhase.During(5, 12)))
    }

    @Test
    fun `after the trip it gives the end date, in English whatever the device language`() {
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        val phase = tripPhase(start, end, LocalDate.of(2026, 7, 1))

        assertEquals(TripPhase.After(LocalDate.of(2026, 6, 27)), phase)
        assertEquals("Ended Jun 27", tripPhaseLabel(phase!!))
    }

    @Test
    fun `unreadable or reversed dates have no phase`() {
        assertNull(tripPhase("?", end, LocalDate.of(2026, 6, 20)))
        assertNull(tripPhase(end, start, LocalDate.of(2026, 6, 20)))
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
        assertEquals("Choose the trip's dates", tripDatesError("", "2025-03-01"))
        assertEquals("End the trip on or after its first day", tripDatesError("2025-03-05", "2025-03-01"))
        assertEquals("Choose the trip's dates again", tripDatesError("03/01/2025", "2025-03-03"))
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

class TripFieldDateTest {

    @Test
    fun `a trip form date reads as a day, with the year only when it isn't this year`() {
        val today = LocalDate.of(2026, 6, 1)
        assertEquals("Sat, Aug 1", tripFieldDate("2026-08-01", today))
        assertEquals("Sun, Aug 1, 2027", tripFieldDate("2027-08-01", today))
        assertEquals("", tripFieldDate("", today))
        assertEquals("08/01/2026", tripFieldDate("08/01/2026", today))
    }

    @Test
    fun `days go to the date picker and back as UTC midnight`() {
        val millis = dateKeyToPickerMillis("2026-08-01")!!
        assertEquals(1785542400000L, millis)
        assertEquals("2026-08-01", pickerMillisToDateKey(millis))
        assertNull(dateKeyToPickerMillis(""))
        assertNull(dateKeyToPickerMillis("Aug 1"))
    }
}
