package com.wergogo.travelnote.util

import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.EventType
import org.junit.Assert.assertEquals
import org.junit.Test

class EventTextTest {

    private val train = Event(
        type = EventType.TRAIN, time = "08:10",
        departFrom = "Paris Gare de Lyon", arriveAt = "Lyon Part-Dieu",
        carrier = "TGV 6611", arrivalTime = "10:06", booking = "QX7R2"
    )

    @Test
    fun `a route reads from and to`() {
        assertEquals("Paris Gare de Lyon → Lyon Part-Dieu", train.headline())
    }

    @Test
    fun `a route's detail joins carrier, arrival and booking`() {
        assertEquals("TGV 6611 · arrives 10:06 · QX7R2", train.detail(is24Hour = true))
        assertEquals("TGV 6611 · arrives 10:06 AM · QX7R2", train.detail(is24Hour = false))
    }

    @Test
    fun `a next-day arrival says so`() {
        assertEquals(
            "TGV 6611 · arrives 10:06 (+1 day) · QX7R2",
            train.copy(arrivesNextDay = true).detail(is24Hour = true)
        )
    }

    @Test
    fun `blank parts of a route are left out`() {
        assertEquals("arrives 10:06", train.copy(carrier = " ", booking = "").detail(is24Hour = true))
        assertEquals("", train.copy(carrier = "", booking = "", arrivalTime = "").detail(is24Hour = true))
    }

    @Test
    fun `next day without an arrival time adds nothing`() {
        assertEquals(
            "TGV 6611",
            train.copy(arrivalTime = "", booking = "", arrivesNextDay = true).detail(is24Hour = true)
        )
    }

    @Test
    fun `an activity reads its title and place`() {
        val visit = Event(type = EventType.ACTIVITY, title = "Louvre", locationName = "Rue de Rivoli")
        assertEquals("Louvre", visit.headline())
        assertEquals("Rue de Rivoli", visit.detail(is24Hour = true))
    }
}
