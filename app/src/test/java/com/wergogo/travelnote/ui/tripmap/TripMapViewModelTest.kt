@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.wergogo.travelnote.ui.tripmap

import com.wergogo.travelnote.MainDispatcherRule
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.repository.FakeDayRepository
import com.wergogo.travelnote.repository.FakeTripRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TripMapViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val trips = FakeTripRepository()
    private val days = FakeDayRepository()

    private fun viewModel() = TripMapViewModel(trips, days, "t1")

    @Test
    fun `plans and expenses with a position become stops, in day and time order`() = runTest {
        trips.tripsSource.value = listOf(Trip(id = "t1", startDate = "2026-06-16", endDate = "2026-06-18"))
        days.setEvents("t1", "2026-06-16", listOf(
            Event(id = "e1", time = "15:00", title = "Hotel check-in", locationName = "Hotel Diamante K", lat = 21.13, lng = -86.74),
            Event(id = "e2", time = "09:00", title = "Breakfast")   // no position: not on the map
        ))
        days.setExpenses("t1", "2026-06-17", listOf(
            Expense(id = "x1", category = ExpenseCategory.FOOD, amount = 11.0, description = "Tacos", placeLabel = "El Fish Fritanga", lat = 21.14, lng = -86.75)
        ))
        days.setEvents("t1", "2026-06-18", listOf(
            Event(id = "e3", time = "08:00", title = "Ruins", lat = 20.21, lng = -87.43),
            Event(id = "e4", time = "07:00", title = "Cenote", lat = 20.25, lng = -87.39)
        ))

        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.isLoading.value)
        assertEquals(listOf("event:e1", "expense:x1", "event:e4", "event:e3"), vm.stops.value.map { it.key })
        val tacos = vm.stops.value[1]
        assertEquals("2026-06-17", tacos.dateKey)
        assertEquals("Tacos", tacos.title)
        assertEquals("El Fish Fritanga", tacos.detail)
        assertEquals(11.0, tacos.amount!!, 0.0)
        assertEquals("Hotel Diamante K", vm.stops.value[0].detail)
    }

    @Test
    fun `a trip with no places has no stops`() = runTest {
        trips.tripsSource.value = listOf(Trip(id = "t1", startDate = "2026-06-16", endDate = "2026-06-17"))
        days.setEvents("t1", "2026-06-16", listOf(Event(id = "e1", time = "10:00", title = "Walk")))

        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.stops.value.isEmpty())
        assertFalse(vm.isLoading.value)
    }

    @Test
    fun `a missing trip stops loading with no stops`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.stops.value.isEmpty())
        assertFalse(vm.isLoading.value)
    }
}
