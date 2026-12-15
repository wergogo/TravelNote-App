package com.wergogo.travelnote.ui.places

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The place list: My position with its address, and a typed name for plans. */
@RunWith(RobolectricTestRunner::class)
class PlacePickerContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var picked: Place? = null
    private var shownOnMap: Place? = null
    private var typed: String? = null
    private var pickedPosition = false
    private var askedNearMe = false

    private fun showPicker(
        query: String = "",
        canSearch: Boolean = true,
        position: Place? = null,
        finding: Boolean = false,
        typedNames: Boolean = false,
        nearbyShown: Boolean = true,
        tripPlaces: List<Place> = emptyList(),
        searchNear: String? = null,
        results: List<Place> = emptyList()
    ) {
        compose.setContent {
            TravelnoteTheme {
                PlacePickerContent(
                    query = query,
                    onQueryChange = {},
                    canSearch = canSearch,
                    results = results,
                    nearby = emptyList(),
                    nearbyShown = nearbyShown,
                    tripPlaces = tripPlaces,
                    searchNear = searchNear,
                    isLoading = false,
                    message = null,
                    positionPlace = position,
                    onPick = { picked = it },
                    findingPositionAddress = finding,
                    onPickPosition = { pickedPosition = true },
                    onNearMe = { askedNearMe = true },
                    onShowOnMap = { shownOnMap = it },
                    onUseTyped = if (typedNames) ({ typed = it }) else null,
                    onDismiss = {}
                )
            }
        }
    }

    @Test
    fun `my position shows the address there, and picking it asks for it`() {
        showPicker(position = Place("5 Rue Soufflot", "75005 Paris", 48.8462, 2.3464))

        compose.onNodeWithText("5 Rue Soufflot, 75005 Paris").assertExists()
        compose.onNodeWithText("My position").performClick()

        assertTrue(pickedPosition)
    }

    @Test
    fun `while the address is looked up, my position says so instead of showing coordinates`() {
        showPicker(position = Place("48.8462, 2.3464", "", 48.8462, 2.3464), finding = true)

        compose.onNodeWithText("Finding the address…").assertExists()
        compose.onNodeWithText("48.8462, 2.3464").assertDoesNotExist()
    }

    @Test
    fun `on another day, Near me stands in for the places around the phone`() {
        showPicker(nearbyShown = false)

        compose.onNodeWithText("Near you").assertDoesNotExist()
        compose.onNodeWithText("My position").assertDoesNotExist()
        compose.onNodeWithText("Near me").performClick()

        assertTrue(askedNearMe)
    }

    @Test
    fun `on another day, the search box is ready to type in`() {
        showPicker(nearbyShown = false)

        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `Near you says so when nothing is around`() {
        showPicker(position = Place("Vista Del Lago Road", "Mendocino County, CA", 39.2373, -123.15), nearbyShown = true)

        compose.onNodeWithText("No places found within 500 m").assertExists()
    }

    @Test
    fun `on today's page, the places near you show without asking`() {
        showPicker(position = Place("5 Rue Soufflot", "75005 Paris", 48.8462, 2.3464), nearbyShown = true)

        compose.onNodeWithText("Near you").assertExists()
        compose.onNodeWithText("Near me").assertDoesNotExist()
    }

    @Test
    fun `places from this trip show before typing, and pick without searching`() {
        val hotel = Place("NALY.TENMA", "Ogimachi 2-chome, Osaka", 34.7020, 135.5120)
        showPicker(nearbyShown = false, tripPlaces = listOf(hotel))

        compose.onNodeWithText("On this trip").assertExists()
        compose.onNodeWithText("NALY.TENMA").performClick()

        assertEquals(hotel, picked)
    }

    @Test
    fun `each search result can be shown on the map, to set its exact spot`() {
        val temple = Place("Kiyomizu Dera", "Higashiyama, Kyoto", 34.9949, 135.7850)
        showPicker(query = "kiyo", results = listOf(temple))

        compose.onNodeWithContentDescription("Show Kiyomizu Dera on the map").performClick()

        assertEquals(temple, shownOnMap)
    }

    @Test
    fun `the line under the box says where search looks first`() {
        showPicker(nearbyShown = false, searchNear = "Kiyomizu Dera")

        compose.onNodeWithText("Searching near Kiyomizu Dera").assertExists()
    }

    @Test
    fun `a plan can use the typed name without a pin, even without a place service`() {
        showPicker(query = "Grandma's house", canSearch = false, typedNames = true)

        compose.onNodeWithText("Use “Grandma's house”").performClick()

        assertEquals("Grandma's house", typed)
    }

    @Test
    fun `an expense isn't offered a typed name`() {
        showPicker(query = "Grandma's house")

        compose.onNodeWithText("Use “Grandma's house”").assertDoesNotExist()
    }
}
