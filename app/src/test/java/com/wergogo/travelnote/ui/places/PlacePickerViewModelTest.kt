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
