package com.wergogo.travelnote.ui.places

import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripPlacesTest {

    private val hotel = Place("NALY.TENMA", "Ogimachi 2-chome, Osaka", 34.7020, 135.5120)
    private val temple = Place("Kiyomizu Dera", "Higashiyama, Kyoto", 34.9949, 135.7850)
    private val station = Place("Kyoto Station", "Shimogyo, Kyoto", 34.9858, 135.7588)

    private fun saved(place: Place, day: String, at: Long) = SavedPlace(place, day, at)

    @Test
    fun `a day's places come from its plans and expenses that have a position and a name`() {
        val events = listOf(
            Event(id = "e1", title = "Temple", locationName = "Kiyomizu Dera", placeAddress = "Higashiyama, Kyoto",
                lat = 34.9949, lng = 135.7850, createdAt = 2),
            Event(id = "e2", title = "Typed only", locationName = "Grandma's house", createdAt = 3)
        )
        val expenses = listOf(
            Expense(id = "x1", placeLabel = "Kyoto Station", placeAddress = "Shimogyo, Kyoto",
                lat = 34.9858, lng = 135.7588, createdAt = 4),
            Expense(id = "x2", placeLabel = "34.9949, 135.7850", lat = 34.9949, lng = 135.7850, createdAt = 5)
        )

        assertEquals(
            listOf(saved(temple, "2026-08-04", 2), saved(station, "2026-08-04", 4)),
            savedPlacesOf("2026-08-04", events, expenses)
        )
    }

    @Test
    fun `places from this trip are the newest first, five at most, each once`() {
        val places = listOf(
            saved(hotel, "2026-08-02", 1),
            saved(temple, "2026-08-04", 5),
            saved(hotel, "2026-08-03", 6),
            saved(station, "2026-08-04", 3),
            saved(Place("A", "", 1.0, 1.0), "2026-08-05", 7),
            saved(Place("B", "", 2.0, 2.0), "2026-08-05", 8),
            saved(Place("C", "", 3.0, 3.0), "2026-08-05", 9)
        )

        assertEquals(listOf("C", "B", "A", "NALY.TENMA", "Kiyomizu Dera"), recentPlaces(places).map { it.name })
    }

    @Test
    fun `search looks near the newest place saved on the day`() {
        val places = listOf(saved(station, "2026-08-04", 3), saved(temple, "2026-08-04", 5), saved(hotel, "2026-08-02", 9))

        assertEquals(temple, dayAnchor(places, "2026-08-04")!!.place)
    }

    @Test
    fun `a day without places looks near the closest day that has some, the earlier on a tie`() {
        val places = listOf(saved(hotel, "2026-08-02", 1), saved(temple, "2026-08-06", 2), saved(station, "2026-08-09", 3))

        assertEquals(hotel, dayAnchor(places, "2026-08-04")!!.place)
        assertEquals(temple, dayAnchor(places, "2026-08-07")!!.place)
    }

    @Test
    fun `a trip without places has no day to look near`() {
        assertNull(dayAnchor(emptyList(), "2026-08-04"))
    }
}
