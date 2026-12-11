package com.wergogo.travelnote.ui.tripoverview

import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.ui.tripoverview.ItineraryItem.Day
import com.wergogo.travelnote.ui.tripoverview.ItineraryItem.EmptyRun
import com.wergogo.travelnote.util.generateDateKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class ItineraryTest {

    private val days = generateDateKeys("2026-06-16", "2026-06-27")
    private val checkIn = Event(id = "e1", time = "15:00", title = "Hotel check-in")
    private val bus = Event(id = "e2", time = "11:00", title = "Bus to Tulum")
    private val plans = mapOf("2026-06-16" to listOf(checkIn), "2026-06-23" to listOf(bus))

    @Test
    fun `days with plans get a row each and empty days fold into runs`() {
        assertEquals(
            listOf(
                Day("2026-06-16", listOf(checkIn), isToday = false),
                EmptyRun("2026-06-17", "2026-06-22", days = 6),
                Day("2026-06-23", listOf(bus), isToday = false),
                EmptyRun("2026-06-24", "2026-06-27", days = 4)
            ),
            itinerary(days, plans, todayKey = null)
        )
    }

    @Test
    fun `today keeps its own row even with nothing planned`() {
        assertEquals(
            listOf(
                Day("2026-06-16", listOf(checkIn), isToday = false),
                EmptyRun("2026-06-17", "2026-06-19", days = 3),
                Day("2026-06-20", emptyList(), isToday = true),
                EmptyRun("2026-06-21", "2026-06-22", days = 2),
                Day("2026-06-23", listOf(bus), isToday = false),
                EmptyRun("2026-06-24", "2026-06-27", days = 4)
            ),
            itinerary(days, plans, todayKey = "2026-06-20")
        )
    }

    @Test
    fun `a single empty day is a run of one`() {
        val shortTrip = generateDateKeys("2026-06-16", "2026-06-18")
        val busy = mapOf("2026-06-16" to listOf(checkIn), "2026-06-18" to listOf(bus))

        assertEquals(
            EmptyRun("2026-06-17", "2026-06-17", days = 1),
            itinerary(shortTrip, busy, todayKey = null)[1]
        )
    }

    @Test
    fun `a trip with nothing planned is one run`() {
        assertEquals(
            listOf(EmptyRun("2026-06-16", "2026-06-27", days = 12)),
            itinerary(days, emptyMap(), todayKey = null)
        )
    }
}
