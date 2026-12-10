package com.wergogo.travelnote.util

import com.wergogo.travelnote.data.model.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class EventTimeTest {

    @Test
    fun `single-digit hours are zero padded`() {
        assertEquals("09:03", normalizeTime("9:03"))
    }

    @Test
    fun `already padded times are unchanged`() {
        assertEquals("18:11", normalizeTime("18:11"))
        assertEquals("00:00", normalizeTime("0:00"))
    }

    @Test
    fun `surrounding spaces are ignored`() {
        assertEquals("07:45", normalizeTime(" 7:45 "))
    }

    @Test
    fun `out-of-range or malformed times are rejected`() {
        listOf("24:00", "12:60", "9:3", "930", "", "ab:cd", "1:2:3").forEach { input ->
            assertNull("\"$input\" should be rejected", normalizeTime(input))
        }
    }

    @Test
    fun `events sort by time of day, earliest first`() {
        val sorted = listOf(event("a", "18:11"), event("b", "21:22"), event("c", "9:03"))
            .sortedWith(EventChronology)

        assertEquals(listOf("c", "a", "b"), sorted.map { it.id })
    }

    @Test
    fun `events with an unreadable time go last, in creation order`() {
        val sorted = listOf(event("x", "", createdAt = 1), event("y", "10:00", createdAt = 2), event("z", "??", createdAt = 3))
            .sortedWith(EventChronology)

        assertEquals(listOf("y", "x", "z"), sorted.map { it.id })
    }

    @Test
    fun `events at the same time keep creation order`() {
        val sorted = listOf(event("second", "09:00", createdAt = 2), event("first", "9:00", createdAt = 1))
            .sortedWith(EventChronology)

        assertEquals(listOf("first", "second"), sorted.map { it.id })
    }

    // ── picking times ────────────────────────────────────────────────────────

    @Test
    fun `a new plan starts at now, rounded up to the next 5 minutes`() {
        assertEquals("14:10", defaultPlanTime(LocalTime.of(14, 7)))
        assertEquals("14:10", defaultPlanTime(LocalTime.of(14, 10, 30)))
        assertEquals("09:05", defaultPlanTime(LocalTime.of(9, 1)))
        assertEquals("00:00", defaultPlanTime(LocalTime.of(23, 58)))
    }

    @Test
    fun `an hour later wraps past midnight`() {
        assertEquals("09:10", oneHourAfter("08:10"))
        assertEquals("00:30", oneHourAfter("23:30"))
        assertNull(oneHourAfter("soon"))
    }

    @Test
    fun `an arrival earlier than the departure is on the next day`() {
        assertTrue(crossesMidnight(departure = "23:40", arrival = "06:15"))
        assertFalse(crossesMidnight(departure = "08:10", arrival = "10:06"))
        assertFalse(crossesMidnight(departure = "08:10", arrival = "08:10"))
        assertFalse(crossesMidnight(departure = "08:10", arrival = ""))
    }

    @Test
    fun `times show in the phone's 12- or 24-hour style`() {
        assertEquals("08:10", displayTime("8:10", is24Hour = true))
        assertEquals("8:10 AM", displayTime("08:10", is24Hour = false))
        assertEquals("12:00 PM", displayTime("12:00", is24Hour = false))
        assertEquals("12:05 AM", displayTime("00:05", is24Hour = false))
        assertEquals("11:40 PM", displayTime("23:40", is24Hour = false))
        assertEquals("soon", displayTime("soon", is24Hour = false))
    }

    @Test
    fun `a time splits into the clock and AM or PM for a narrow column`() {
        assertEquals("10:06" to "PM", displayTimeParts("22:06", is24Hour = false))
        assertEquals("12:00" to "AM", displayTimeParts("00:00", is24Hour = false))
        assertEquals("22:06" to "", displayTimeParts("22:06", is24Hour = true))
        assertEquals("soon" to "", displayTimeParts("soon", is24Hour = false))
    }

    @Test
    fun `a picked hour and minute are stored as HH colon mm`() {
        assertEquals("08:05", timeOfDay(hour = 8, minute = 5))
        assertEquals("23:59", timeOfDay(hour = 23, minute = 59))
    }

    private fun event(id: String, time: String, createdAt: Long = 0) =
        Event(id = id, time = time, createdAt = createdAt)
}
