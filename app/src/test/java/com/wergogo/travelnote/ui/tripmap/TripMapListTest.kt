package com.wergogo.travelnote.ui.tripmap

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.ui.map.MapPin
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The trip map's list: a tap highlights a place and centres the map on it; its chevron opens the day. */
@RunWith(RobolectricTestRunner::class)
class TripMapListTest {

    @get:Rule
    val compose = createComposeRule()

    private val stops = listOf(
        MapStop("event:e1", "2026-06-16", "15:00", "Hotel check-in", "Hotel Diamante K", 21.13, -86.74),
        MapStop("event:e2", "2026-06-20", "09:30", "Snorkel, Isla Mujeres", "Playa Norte", 21.26, -86.75)
    )
    private var focus: MapPin? = null
    private var opened: String? = null

    private fun showMap() {
        compose.setContent {
            TravelnoteTheme {
                TripMapContent(
                    tripName = "Cancún",
                    currency = "USD",
                    stops = stops,
                    isLoading = false,
                    onBack = {},
                    onOpenDay = { opened = it },
                    map = { _, focused, modifier -> focus = focused; Box(modifier) }
                )
            }
        }
    }

    @Test
    fun `tapping a place highlights it and centres the map on its pin, without leaving`() {
        showMap()

        compose.onNodeWithText("Snorkel, Isla Mujeres").performClick()

        compose.onNodeWithText("Snorkel, Isla Mujeres").assertIsSelected()
        compose.onNodeWithText("Hotel check-in").assertIsNotSelected()
        assertEquals(MapPin(21.26, -86.75, "2"), focus)
        assertNull(opened)
    }

    @Test
    fun `a place's chevron opens its day`() {
        showMap()

        compose.onNodeWithContentDescription("Open Sat 06/20").performClick()

        assertEquals("2026-06-20", opened)
    }
}
