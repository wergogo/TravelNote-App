package com.wergogo.travelnote.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventTypeTest {

    @Test
    fun `stored types are read in any case`() {
        assertEquals(EventType.FLIGHT, EventType.fromStored("flight"))
        assertEquals(EventType.TRAIN, EventType.fromStored("train"))
        assertEquals(EventType.FERRY, EventType.fromStored("FERRY"))
    }

    @Test
    fun `unknown or missing types are read as activities`() {
        assertEquals(EventType.ACTIVITY, EventType.fromStored("hike"))
        assertEquals(EventType.ACTIVITY, EventType.fromStored(""))
        assertEquals(EventType.ACTIVITY, EventType.fromStored(null))
    }

    @Test
    fun `every type except an activity is a route`() {
        assertFalse(EventType.ACTIVITY.isRoute)
        EventType.entries.filter { it != EventType.ACTIVITY }
            .forEach { assertTrue("${it.name} should be a route", it.isRoute) }
    }

    @Test
    fun `types are listed in the order the picker shows them`() {
        assertEquals(
            listOf(
                EventType.ACTIVITY, EventType.FLIGHT, EventType.TRAIN,
                EventType.BUS, EventType.FERRY, EventType.CAR
            ),
            EventType.entries
        )
    }
}
