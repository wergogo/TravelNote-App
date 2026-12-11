@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.wergogo.travelnote.ui.daydetail

import com.wergogo.travelnote.MainDispatcherRule
import com.wergogo.travelnote.data.model.Day
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.Note
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.repository.FakeDayRepository
import com.wergogo.travelnote.repository.FakeDayRepository.Target
import com.wergogo.travelnote.repository.FakeTripRepository
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertFalse

class DayDetailViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val trips = FakeTripRepository()
    private val days = FakeDayRepository()
    private val date = "2025-05-02"

    private fun viewModel() = DayDetailViewModel(trips, days, "t1", date)

    @Test
    fun `exposes trip, day, events, expenses and notes for the date`() = runTest {
        val trip = Trip(id = "t1", name = "Rome")
        val day = Day(date = date, stayName = "Hotel Roma", stayCost = 120.0)
        val events = listOf(Event(id = "e1", title = "Colosseum"))
        val expenses = listOf(Expense(id = "x1", amount = 8.0))
        val notes = listOf(Note(id = "n1", text = "Bring tickets"))
        trips.tripsSource.value = listOf(trip)
        days.setDay("t1", date, day)
        days.setEvents("t1", date, events)
        days.setExpenses("t1", date, expenses)
        days.setNotes("t1", date, notes)

        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(trip, vm.trip.value)
        assertEquals(day, vm.day.value)
        assertEquals(events, vm.events.value)
        assertEquals(expenses, vm.expenses.value)
        assertEquals(notes, vm.notes.value)
    }

    @Test
    fun `the day counts as loaded only once plans, expenses and notes have all answered`() = runTest {
        days.holdBack("t1", date)

        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.loaded.value)

        days.setEvents("t1", date, emptyList())
        days.setExpenses("t1", date, emptyList())
        advanceUntilIdle()
        assertFalse(vm.loaded.value)

        days.setNotes("t1", date, emptyList())
        advanceUntilIdle()
        assertTrue(vm.loaded.value)
    }

    @Test
    fun `events are listed by time of day, not in the order they were added`() = runTest {
        days.setEvents(
            "t1", date,
            listOf(
                Event(id = "evening", time = "18:11", createdAt = 1),
                Event(id = "night", time = "21:22", createdAt = 2),
                Event(id = "morning", time = "9:03", createdAt = 3)   // saved before times were padded
            )
        )

        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("morning", "evening", "night"), vm.events.value.map { it.id })
    }

    @Test
    fun `trip stays null when it does not exist`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertNull(vm.trip.value)
    }

    @Test
    fun `state follows later emissions`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        days.setEvents("t1", date, listOf(Event(id = "e9")))
        days.setNotes("t1", date, listOf(Note(id = "n9")))
        advanceUntilIdle()

        assertEquals(listOf("e9"), vm.events.value.map { it.id })
        assertEquals(listOf("n9"), vm.notes.value.map { it.id })
    }

    @Test
    fun `shows only the data of the requested date`() = runTest {
        days.setEvents("t1", date, listOf(Event(id = "mine")))
        days.setEvents("t1", "2025-05-03", listOf(Event(id = "other-day")))

        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("mine"), vm.events.value.map { it.id })
    }

    @Test
    fun `shows only the data of this trip`() = runTest {
        days.setEvents("t1", date, listOf(Event(id = "mine")))
        days.setEvents("other-trip", date, listOf(Event(id = "other-trip-event")))
        days.setExpenses("t1", date, listOf(Expense(id = "my-expense")))
        days.setExpenses("other-trip", date, listOf(Expense(id = "other-trip-expense")))

        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("mine"), vm.events.value.map { it.id })
        assertEquals(listOf("my-expense"), vm.expenses.value.map { it.id })
    }

    @Test
    fun `deleting selected entries removes each one from this trip and date`() = runTest {
        val vm = viewModel()

        vm.deleteEntries(listOf(EntryKeys.event("e1"), EntryKeys.expense("x1"), EntryKeys.note("n1")))
        advanceUntilIdle()

        assertEquals(listOf(Target("t1", date, "e1")), days.deletedEvents)
        assertEquals(listOf(Target("t1", date, "x1")), days.deletedExpenses)
        assertEquals(listOf(Target("t1", date, "n1")), days.deletedNotes)
        assertNull(vm.deleteMessage.value)
    }

    @Test
    fun `when some deletes fail the message says how many`() = runTest {
        days.deleteExpenseResult = Result.failure(Exception("Not allowed: expense"))
        val vm = viewModel()

        vm.deleteEntries(listOf(EntryKeys.event("e1"), EntryKeys.expense("x1")))
        advanceUntilIdle()

        assertEquals(listOf(Target("t1", date, "e1")), days.deletedEvents)
        assertEquals("Couldn't delete 1 of 2 entries. Check your connection and try again.", vm.deleteMessage.value)
    }

    @Test
    fun `when every delete fails the message says nothing was deleted`() = runTest {
        days.deleteNoteResult = Result.failure(Exception("offline"))
        val vm = viewModel()

        vm.deleteEntries(listOf(EntryKeys.note("n1")))
        advanceUntilIdle()

        assertEquals("Couldn't delete that. Check your connection and try again.", vm.deleteMessage.value)

        vm.clearDeleteMessage()
        assertNull(vm.deleteMessage.value)
    }

    @Test
    fun `a trip deleted while one of its days is open is reported as missing`() = runTest {
        trips.tripsSource.value = listOf(Trip(id = "t1", name = "Rome"))
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.tripMissing.value)

        trips.tripsSource.value = emptyList()
        advanceUntilIdle()

        assertTrue(vm.tripMissing.value)
    }
}
