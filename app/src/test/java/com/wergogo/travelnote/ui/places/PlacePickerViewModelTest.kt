@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.wergogo.travelnote.ui.places

import com.wergogo.travelnote.DefaultLocaleRule
import com.wergogo.travelnote.MainDispatcherRule
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.repository.FakePlaceSearch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.util.Locale

class PlacePickerViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    @get:Rule val localeRule = DefaultLocaleRule()

    private val search = FakePlaceSearch()
    private val cafe = Place(name = "Café", address = "Paris", lat = 1.0, lng = 2.0)

    private val today = LocalDate.of(2026, 8, 4)
    private val temple = Place("Kiyomizu Dera", "Higashiyama, Kyoto", 34.9949, 135.7850)
    private val hotel = Place("NALY.TENMA", "Ogimachi 2-chome, Osaka", 34.7020, 135.5120)

    private fun pickerFor(
        day: String,
        trip: TripPlaces,
        points: MutableMap<String, Pair<Double, Double>> = mutableMapOf()
    ) = PlacePickerViewModel(search, dateKey = day, today = { today }, loadTrip = { trip }, destinationPoints = points)

    @Test
    fun `a place chosen for the map keeps its name and address where the pin was moved`() = runTest {
        val vm = PlacePickerViewModel(search)
        vm.chooseOnMap(temple)

        val spot = vm.useSpot(34.9953, 135.7853)   // about 50 m away: the gate, say

        assertEquals(Place("Kiyomizu Dera", "Higashiyama, Kyoto", 34.9953, 135.7853), spot)
        assertEquals(0, search.addressLookups)
    }

    @Test
    fun `a spot far from the chosen place is named by the address there, like a dropped pin`() = runTest {
        search.addressResult = Result.success(Place("Gojo-dori", "Kyoto", 0.0, 0.0))
        val vm = PlacePickerViewModel(search)
        vm.chooseOnMap(temple)

        val spot = vm.useSpot(34.9949, 135.7600)   // about 2 km west

        assertEquals(Place("Gojo-dori", "Kyoto", 34.9949, 135.7600), spot)
        assertEquals(1, search.addressLookups)
    }

    @Test
    fun `with nothing chosen, the spot is named by the address there`() = runTest {
        search.addressResult = Result.success(Place("5 Rue Soufflot", "75005 Paris", 0.0, 0.0))
        val vm = PlacePickerViewModel(search)
        vm.chooseOnMap(temple)
        vm.clearMapChoice()

        assertEquals("5 Rue Soufflot", vm.useSpot(48.8462, 2.3464).name)
    }

    @Test
    fun `the map opens at the chosen place, else the phone, else the day's place`() = runTest {
        val vm = pickerFor("2026-08-04", TripPlaces(places = listOf(SavedPlace(temple, "2026-08-04", 2))))
        advanceUntilIdle()
        assertEquals(34.9949 to 135.7850, vm.mapStart)

        vm.onPosition(35.0, 135.77)
        advanceUntilIdle()
        assertEquals(35.0 to 135.77, vm.mapStart)

        vm.chooseOnMap(hotel)
        assertEquals(34.7020 to 135.5120, vm.mapStart)
    }

    @Test
    fun `places from this trip load as the picker opens`() = runTest {
        val vm = pickerFor("2026-08-06", TripPlaces(places = listOf(SavedPlace(hotel, "2026-08-02", 1), SavedPlace(temple, "2026-08-04", 2))))
        advanceUntilIdle()

        assertEquals(listOf(temple, hotel), vm.tripPlaces)
    }

    @Test
    fun `search leans toward the day's newest place, and says so`() = runTest {
        val vm = pickerFor("2026-08-04", TripPlaces(places = listOf(SavedPlace(hotel, "2026-08-02", 1), SavedPlace(temple, "2026-08-04", 2))))
        advanceUntilIdle()

        vm.onQueryChange("fushimi")
        advanceUntilIdle()

        assertEquals("Kiyomizu Dera", vm.searchNear)
        assertEquals(listOf(34.9949 to 135.7850), search.searchedNear)
    }

    @Test
    fun `with no places on the trip, search leans toward the destination, looked up once`() = runTest {
        search.searchResults["Cancún, Mexico"] = Result.success(listOf(Place("Cancún", "Quintana Roo, Mexico", 21.16, -86.85)))
        val points = mutableMapOf<String, Pair<Double, Double>>()
        val vm = pickerFor("2026-06-20", TripPlaces(destination = "Cancún, Mexico"), points)
        advanceUntilIdle()

        vm.onQueryChange("tulum")
        advanceUntilIdle()
        vm.onQueryChange("playa")
        advanceUntilIdle()

        assertEquals("Cancún, Mexico", vm.searchNear)
        assertEquals(listOf("Cancún, Mexico", "tulum", "playa"), search.searches)
        assertEquals(listOf(null, 21.16 to -86.85, 21.16 to -86.85), search.searchedNear)
        assertEquals(21.16 to -86.85, points["Cancún, Mexico"])
    }

    @Test
    fun `a destination looked up before costs no new request`() = runTest {
        val points = mutableMapOf("Cancún, Mexico" to (21.16 to -86.85))
        val vm = pickerFor("2026-06-20", TripPlaces(destination = "Cancún, Mexico"), points)
        advanceUntilIdle()

        vm.onQueryChange("tulum")
        advanceUntilIdle()

        assertEquals(listOf("tulum"), search.searches)
        assertEquals(listOf(21.16 to -86.85), search.searchedNear)
    }

    @Test
    fun `on today's page, search leans toward the phone once its position is known`() = runTest {
        val vm = pickerFor("2026-08-04", TripPlaces(places = listOf(SavedPlace(temple, "2026-08-04", 2))))
        advanceUntilIdle()
        vm.onPosition(35.0, 135.77)
        advanceUntilIdle()

        vm.onQueryChange("coffee")
        advanceUntilIdle()

        assertEquals("you", vm.searchNear)
        assertEquals(listOf(35.0 to 135.77), search.searchedNear)
    }

    @Test
    fun `with nothing to go on, search leans nowhere in particular`() = runTest {
        val vm = pickerFor("2026-08-06", TripPlaces())
        advanceUntilIdle()

        vm.onQueryChange("coffee")
        advanceUntilIdle()

        assertNull(vm.searchNear)
        assertEquals(listOf<Pair<Double, Double>?>(null), search.searchedNear)
    }

    @Test
    fun `on today's page the picker finds the position as it opens`() = runTest {
        val vm = PlacePickerViewModel(search, dateKey = "2026-08-04", today = { today })

        assertTrue(vm.locatesOnOpen)
        assertTrue(vm.nearbyShown)
    }

    @Test
    fun `on any other day it waits for Near me`() = runTest {
        val vm = PlacePickerViewModel(search, dateKey = "2026-08-06", today = { today })

        assertFalse(vm.locatesOnOpen)
        assertFalse(vm.nearbyShown)

        vm.showNearby()
        assertTrue(vm.nearbyShown)
    }

    @Test
    fun `a position loads the places near it`() = runTest {
        search.nearbyResult = Result.success(listOf(cafe))
        val vm = PlacePickerViewModel(search)

        vm.onPosition(48.8462, 2.3464)
        advanceUntilIdle()

        assertEquals(listOf(cafe), vm.nearby)
        assertFalse(vm.isLoading)
        assertNull(vm.message)
    }

    @Test
    fun `nearby places that fail to load leave a message`() = runTest {
        search.nearbyResult = Result.failure(IOException("offline"))
        val vm = PlacePickerViewModel(search)

        vm.onPosition(48.8462, 2.3464)
        advanceUntilIdle()

        assertEquals(emptyList<Place>(), vm.nearby)
        assertEquals("Couldn't load places near you. Check your connection.", vm.message)
    }

    @Test
    fun `typing searches after a short pause, for the latest text only`() = runTest {
        search.searchResult = Result.success(listOf(cafe))
        val vm = PlacePickerViewModel(search)

        vm.onQueryChange("ca")
        advanceTimeBy(PlacePickerViewModel.SEARCH_PAUSE_MS / 2)
        vm.onQueryChange("caf")
        advanceUntilIdle()

        assertEquals(listOf("caf"), search.searches)
        assertEquals(listOf(cafe), vm.results)
    }

    @Test
    fun `one letter doesn't search yet, the second does`() = runTest {
        search.searchResult = Result.success(listOf(cafe))
        val vm = PlacePickerViewModel(search)

        vm.onQueryChange("k")
        advanceUntilIdle()
        assertTrue(search.searches.isEmpty())
        assertEquals(emptyList<Place>(), vm.results)

        vm.onQueryChange("ky")
        advanceUntilIdle()
        assertEquals(listOf("ky"), search.searches)
    }

    @Test
    fun `text already searched in this picker is answered without a new request`() = runTest {
        search.searchResult = Result.success(listOf(cafe))
        val vm = PlacePickerViewModel(search)

        vm.onQueryChange("kyo")
        advanceUntilIdle()
        vm.onQueryChange("kyot")
        advanceUntilIdle()
        vm.onQueryChange("kyo")
        advanceUntilIdle()

        assertEquals(listOf("kyo", "kyot"), search.searches)
        assertEquals(listOf(cafe), vm.results)
    }

    @Test
    fun `clearing the text clears the results without searching`() = runTest {
        search.searchResult = Result.success(listOf(cafe))
        val vm = PlacePickerViewModel(search)
        vm.onQueryChange("caf")
        advanceUntilIdle()

        vm.onQueryChange("")
        advanceUntilIdle()

        assertEquals(emptyList<Place>(), vm.results)
        assertEquals(listOf("caf"), search.searches)
    }

    @Test
    fun `without a place service nothing is asked and my position is still offered`() = runTest {
        val offline = FakePlaceSearch(isAvailable = false)
        val vm = PlacePickerViewModel(offline)

        vm.onPosition(48.8462, 2.3464)
        vm.onQueryChange("caf")
        advanceUntilIdle()

        assertFalse(vm.canSearch)
        assertTrue(offline.searches.isEmpty())
        assertEquals(Place(name = "48.8462, 2.3464", address = "", lat = 48.8462, lng = 2.3464), vm.positionPlace())
    }

    @Test
    fun `my position uses dot decimals whatever the device language`() = runTest {
        Locale.setDefault(Locale.GERMANY)   // restored by localeRule
        val vm = PlacePickerViewModel(search)

        vm.onPosition(48.8462, 2.3464)

        assertEquals("48.8462, 2.3464", vm.positionPlace()!!.name)
    }

    @Test
    fun `a dropped pin is named by the address there, at the pin's own position`() = runTest {
        search.addressResult = Result.success(Place(name = "5 Rue Soufflot", address = "75005 Paris", lat = 48.84621, lng = 2.34639))
        val vm = PlacePickerViewModel(search)

        val place = vm.placeAt(48.8462, 2.3464)

        assertEquals(Place(name = "5 Rue Soufflot", address = "75005 Paris", lat = 48.8462, lng = 2.3464), place)
    }

    @Test
    fun `a dropped pin without an address is named by its coordinates`() = runTest {
        search.addressResult = Result.failure(IOException("offline"))
        assertEquals("48.8462, 2.3464", PlacePickerViewModel(search).placeAt(48.8462, 2.3464).name)

        val offline = PlacePickerViewModel(FakePlaceSearch(isAvailable = false))
        assertEquals(Place(name = "48.8462, 2.3464", address = "", lat = 48.8462, lng = 2.3464), offline.placeAt(48.8462, 2.3464))
    }

    @Test
    fun `there is no position place before the position is known`() = runTest {
        assertNull(PlacePickerViewModel(search).positionPlace())
        assertNull(PlacePickerViewModel(search).pickPosition())
    }

    @Test
    fun `my position shows and saves the street address there, at the phone's own position`() = runTest {
        search.addressResult = Result.success(Place(name = "5 Rue Soufflot", address = "75005 Paris", lat = 48.84621, lng = 2.34639))
        val vm = PlacePickerViewModel(search)

        vm.onPosition(48.8462, 2.3464)
        advanceUntilIdle()

        val address = Place(name = "5 Rue Soufflot", address = "75005 Paris", lat = 48.8462, lng = 2.3464)
        assertFalse(vm.findingPositionAddress)
        assertEquals(address, vm.positionPlace())
        assertEquals(address, vm.pickPosition())
    }

    @Test
    fun `my position looks the address up again when it wasn't known yet`() = runTest {
        search.addressResult = Result.failure(IOException("offline"))
        val vm = PlacePickerViewModel(search)
        vm.onPosition(48.8462, 2.3464)
        advanceUntilIdle()
        assertEquals("48.8462, 2.3464", vm.positionPlace()!!.name)

        search.addressResult = Result.success(Place(name = "5 Rue Soufflot", address = "75005 Paris", lat = 0.0, lng = 0.0))

        assertEquals("5 Rue Soufflot", vm.pickPosition()!!.name)
    }

    @Test
    fun `my position saves coordinates only when there's no address to be had`() = runTest {
        search.addressResult = Result.failure(IOException("offline"))
        val vm = PlacePickerViewModel(search)
        vm.onPosition(48.8462, 2.3464)
        advanceUntilIdle()

        assertEquals(Place(name = "48.8462, 2.3464", address = "", lat = 48.8462, lng = 2.3464), vm.pickPosition())
    }
}
