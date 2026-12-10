@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.wergogo.travelnote.ui.addevent

import com.wergogo.travelnote.DefaultLocaleRule
import com.wergogo.travelnote.MainDispatcherRule
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.EventDraft
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.repository.FakeAuthRepository
import com.wergogo.travelnote.repository.FakeDayRepository
import com.wergogo.travelnote.repository.FakeTripRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime
import java.util.Locale

class AddEventViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()
    @get:Rule val localeRule = DefaultLocaleRule(Locale.US)

    private val auth = FakeAuthRepository().apply { currentUserId = "me" }
    private val trips = FakeTripRepository()
    private val days = FakeDayRepository()
    private val date = "2025-05-02"

    private val me = Member(userId = "me", nickname = "Me", avatarId = "avatar_02")
    private val bob = Member(userId = "bob", nickname = "Bob", avatarId = "avatar_03")

    init {
        trips.setMembers("t1", listOf(me, bob))
    }

    private fun addViewModel() = AddEventViewModel(days, trips, auth, "t1", date, null)
    private fun editViewModel(eventId: String) = AddEventViewModel(days, trips, auth, "t1", date, eventId)

    private fun AddEventViewModel.fillValidActivity() {
        eventType = EventType.ACTIVITY
        time = "14:30"
        title = "Colosseum"
    }

    private fun AddEventViewModel.fillValidFlight() {
        eventType = EventType.FLIGHT
        time = "08:05"
        departFrom = "pek"
        arriveAt = "fco"
        carrier = "ca 959"
    }

    private fun AddEventViewModel.fillValidTrain() {
        eventType = EventType.TRAIN
        time = "08:10"
        departFrom = "Paris Gare de Lyon"
        arriveAt = "Lyon Part-Dieu"
    }

    @Test
    fun `the money field follows the trip's currency`() = runTest {
        trips.tripsSource.value = listOf(Trip(id = "t1", currency = "EUR"))

        val vm = addViewModel()
        advanceUntilIdle()

        assertEquals("EUR", vm.currency)
    }

    // ---- validation ----

    @Test
    fun `blank time shows validation error and does not call repository`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); time = " " }

        assertFalse(vm.save())

        assertEquals("Choose a time", vm.fieldErrors[PlanField.TIME])
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `time that is not HH colon mm shows format error`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }

        for (bad in listOf("1430", "ab:cd", "12:5", "12:345", "12-30")) {
            vm.time = bad
            assertFalse("time '$bad'", vm.save())
            assertEquals("Choose the time on the clock", vm.fieldErrors[PlanField.TIME])
        }
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `out of range hours or minutes show range error`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }

        for (bad in listOf("24:00", "99:00", "12:60")) {
            vm.time = bad
            assertFalse("time '$bad'", vm.save())
            assertEquals("Choose the time on the clock", vm.fieldErrors[PlanField.TIME])
        }
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `every problem shows at once, each on its field, and editing a field clears its message`() = runTest {
        val vm = addViewModel().apply { fillValidTrain(); departFrom = ""; arriveAt = ""; cost = "12,5,0" }

        assertFalse(vm.save())
        assertEquals(setOf(PlanField.FROM, PlanField.TO, PlanField.COST), vm.fieldErrors.keys)
        assertNull(vm.errorMessage)

        vm.fieldEdited(PlanField.FROM)
        assertEquals(setOf(PlanField.TO, PlanField.COST), vm.fieldErrors.keys)
    }

    @Test
    fun `a new plan has changes only once something is typed, and none once saved`() = runTest {
        val vm = addViewModel()
        assertFalse(vm.hasChanges)

        vm.fillValidActivity()
        assertTrue(vm.hasChanges)

        vm.submit()
        advanceUntilIdle()
        assertFalse(vm.hasChanges)
    }

    @Test
    fun `a plan being edited has changes only once something differs from what loaded`() = runTest {
        days.setEvents("t1", date, listOf(Event(id = "e1", time = "10:00", title = "Louvre", authorId = "me")))
        val vm = editViewModel("e1")
        advanceUntilIdle()
        assertFalse(vm.hasChanges)

        vm.title = "Louvre, again"
        assertTrue(vm.hasChanges)
    }

    @Test
    fun `boundary times 00 00 and 23 59 are accepted`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }

        vm.time = "00:00"
        assertTrue(vm.save())
        vm.time = "23:59"
        assertTrue(vm.save())
    }

    @Test
    fun `non numeric cost shows validation error and does not call repository`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); cost = "abc" }

        assertFalse(vm.save())

        assertEquals("Enter a cost like 12.50, or leave it empty", vm.fieldErrors[PlanField.COST])
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `blank cost is saved as zero`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); cost = "" }

        assertTrue(vm.save())

        assertEquals(0.0, days.lastEventDraft!!.cost, 0.0)
    }

    @Test
    fun `flight without airports shows validation error`() = runTest {
        val vm = addViewModel().apply { fillValidFlight(); arriveAt = "" }

        assertFalse(vm.save())
        assertEquals(mapOf(PlanField.TO to "Add where it arrives"), vm.fieldErrors)

        vm.arriveAt = "FCO"
        vm.departFrom = " "
        assertFalse(vm.save())
        assertEquals(mapOf(PlanField.FROM to "Add where it leaves from"), vm.fieldErrors)
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `flight does not require a title`() = runTest {
        val vm = addViewModel().apply { fillValidFlight(); title = "" }

        assertTrue(vm.save())
    }

    @Test
    fun `activity without title shows validation error`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); title = "  " }

        assertFalse(vm.save())

        assertEquals("Add what you're doing", vm.fieldErrors[PlanField.TITLE])
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `activity does not require from and to`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); departFrom = ""; arriveAt = "" }

        assertTrue(vm.save())
    }

    // ---- saved draft ----

    @Test
    fun `activity draft carries trimmed values and targets this trip and date`() = runTest {
        val vm = addViewModel().apply {
            fillValidActivity()
            title = "  Colosseum tour "
            locationName = " Piazza del Colosseo "
            cost = "25.5"
        }

        assertTrue(vm.save())

        assertEquals(
            EventDraft(
                type = EventType.ACTIVITY,
                time = "14:30",
                cost = 25.5,
                title = "Colosseum tour",
                locationName = "Piazza del Colosseo",
                eventId = null
            ),
            days.lastEventDraft
        )
        assertEquals(listOf(FakeDayRepository.Target("t1", date)), days.eventWrites)
    }

    @Test
    fun `flight draft upper-cases and trims airports and flight number`() = runTest {
        val vm = addViewModel().apply { fillValidFlight(); carrier = " ca 959 " }

        assertTrue(vm.save())

        val draft = days.lastEventDraft!!
        assertEquals(EventType.FLIGHT, draft.type)
        assertEquals("PEK", draft.departFrom)
        assertEquals("FCO", draft.arriveAt)
        assertEquals("CA 959", draft.carrier)
        assertEquals("Flight · PEK → FCO", draft.title)
    }

    // ---- routes ----

    @Test
    fun `a train without from or to shows validation error`() = runTest {
        val vm = addViewModel().apply { fillValidTrain(); arriveAt = " " }

        assertFalse(vm.save())

        assertEquals("Add where it arrives", vm.fieldErrors[PlanField.TO])
        assertEquals(0, days.upsertEventCalls)
    }

    @Test
    fun `a train draft keeps its text as typed and gets a readable title for older versions`() = runTest {
        val vm = addViewModel().apply {
            fillValidTrain()
            carrier = " TGV 6611 "
            arrivalTime = "10:06"
            booking = " QX7R2, seat 41 "
            cost = "54"
        }

        assertTrue(vm.save())

        val draft = days.lastEventDraft!!
        assertEquals(EventType.TRAIN, draft.type)
        assertEquals("08:10", draft.time)
        assertEquals("Paris Gare de Lyon", draft.departFrom)
        assertEquals("Lyon Part-Dieu", draft.arriveAt)
        assertEquals("TGV 6611", draft.carrier)
        assertEquals("10:06", draft.arrivalTime)
        assertFalse(draft.arrivesNextDay)
        assertEquals("QX7R2, seat 41", draft.booking)
        assertEquals(54.0, draft.cost, 0.0)
        // 1.0.2 shows a type it doesn't know as an activity with this title.
        assertEquals("Train · Paris Gare de Lyon → Lyon Part-Dieu", draft.title)
    }

    @Test
    fun `an arrival time is optional but must be a valid time`() = runTest {
        val vm = addViewModel().apply { fillValidTrain(); arrivalTime = "25:00" }

        assertFalse(vm.save())
        assertEquals("Choose the arrival on the clock, or clear it", vm.fieldErrors[PlanField.ARRIVAL])

        vm.arrivalTime = "10.06"
        assertFalse(vm.save())
        assertEquals("Choose the arrival on the clock, or clear it", vm.fieldErrors[PlanField.ARRIVAL])

        vm.arrivalTime = "9:05"
        assertTrue(vm.save())
        assertEquals("09:05", days.lastEventDraft!!.arrivalTime)
    }

    // ---- picking times ----

    @Test
    fun `a new plan starts at the current time, rounded up to 5 minutes`() = runTest {
        val vm = AddEventViewModel(days, trips, auth, "t1", date, null, clock = { LocalTime.of(14, 7) })

        assertEquals("14:10", vm.time)
    }

    @Test
    fun `an arrival earlier than the departure turns next day on, and a later one off`() = runTest {
        val vm = addViewModel().apply { fillValidTrain() }

        vm.pickTime("23:40")
        vm.pickArrival("06:15")
        assertTrue(vm.arrivesNextDay)

        vm.pickArrival("23:55")
        assertFalse(vm.arrivesNextDay)
    }

    @Test
    fun `moving the departure re-checks next day`() = runTest {
        val vm = addViewModel().apply { fillValidTrain() }
        vm.pickTime("08:00")
        vm.pickArrival("06:15")
        assertTrue(vm.arrivesNextDay)

        vm.pickTime("05:00")

        assertFalse(vm.arrivesNextDay)
    }

    @Test
    fun `clearing the arrival turns next day off`() = runTest {
        val vm = addViewModel().apply { fillValidTrain() }
        vm.pickTime("23:40")
        vm.pickArrival("06:15")

        vm.clearArrival()

        assertEquals("", vm.arrivalTime)
        assertFalse(vm.arrivesNextDay)
    }

    @Test
    fun `the arrival picker opens an hour after departure`() = runTest {
        val vm = addViewModel().apply { fillValidTrain() }   // departs 08:10

        assertEquals("09:10", vm.arrivalPickerStart)
        vm.pickArrival("10:06")
        assertEquals("10:06", vm.arrivalPickerStart)
    }

    // ---- submitting ----

    @Test
    fun `submitting saves once even when tapped twice, then reports it saved`() = runTest {
        val gate = CompletableDeferred<Unit>()
        days.gate = gate
        val vm = addViewModel().apply { fillValidActivity() }

        vm.submit()
        vm.submit()
        runCurrent()
        assertFalse(vm.saved)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, days.upsertEventCalls)
        assertTrue(vm.saved)
    }

    @Test
    fun `a failed submit stays on the form with the error`() = runTest {
        days.upsertEventResult = Result.failure(Exception("offline"))
        val vm = addViewModel().apply { fillValidActivity() }

        vm.submit()
        advanceUntilIdle()

        assertFalse(vm.saved)
        assertEquals("offline", vm.errorMessage)
    }

    // ---- places ----

    @Test
    fun `a chosen place fills an activity's location, address and position`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }

        vm.usePlace(Place(name = "Colosseo", address = "Piazza del Colosseo, Roma", lat = 41.89, lng = 12.49))
        assertTrue(vm.save())

        val draft = days.lastEventDraft!!
        assertEquals("Colosseo", draft.locationName)
        assertEquals("Piazza del Colosseo, Roma", draft.placeAddress)
        assertEquals(41.89, draft.lat!!, 0.0)
        assertEquals(12.49, draft.lng!!, 0.0)
    }

    @Test
    fun `typing a different location drops the chosen place's position`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        vm.usePlace(Place(name = "Colosseo", address = "Roma", lat = 41.89, lng = 12.49))

        vm.onLocationNameChange("Colosseum, upper level")
        assertTrue(vm.save())

        val draft = days.lastEventDraft!!
        assertEquals("Colosseum, upper level", draft.locationName)
        assertNull(draft.lat)
        assertNull(draft.lng)
        assertEquals("", draft.placeAddress)
    }

    @Test
    fun `a route doesn't keep an activity's place`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        vm.usePlace(Place(name = "Colosseo", address = "Roma", lat = 41.89, lng = 12.49))

        vm.fillValidTrain()
        assertTrue(vm.save())

        assertNull(days.lastEventDraft!!.lat)
        assertEquals("", days.lastEventDraft!!.placeAddress)
    }

    @Test
    fun `editing an activity pre-loads its place`() = runTest {
        days.setEvents("t1", date,
            listOf(Event(id = "e1", title = "Colosseum", time = "10:00",
                locationName = "Colosseo", lat = 41.89, lng = 12.49, placeAddress = "Roma"))
        )

        val vm = editViewModel("e1")
        advanceUntilIdle()

        assertEquals("Colosseo", vm.locationName)
        assertEquals(41.89, vm.lat!!, 0.0)
        assertEquals("Roma", vm.placeAddress)
    }

    @Test
    fun `next day is kept with an arrival time and dropped without one`() = runTest {
        val vm = addViewModel().apply { fillValidTrain(); arrivalTime = "06:40"; arrivesNextDay = true }

        assertTrue(vm.save())
        assertTrue(days.lastEventDraft!!.arrivesNextDay)

        vm.arrivalTime = ""
        assertTrue(vm.save())
        assertFalse(days.lastEventDraft!!.arrivesNextDay)
    }

    @Test
    fun `failure surfaces the repository error message`() = runTest {
        days.upsertEventResult = Result.failure(Exception("Offline"))
        val vm = addViewModel().apply { fillValidActivity() }

        assertFalse(vm.save())

        assertEquals("Offline", vm.errorMessage)
        assertFalse(vm.isLoading)
    }

    @Test
    fun `failure without a message falls back to a default message`() = runTest {
        days.upsertEventResult = Result.failure(Exception())
        val vm = addViewModel().apply { fillValidActivity() }

        vm.save()

        assertEquals("Failed to save event", vm.errorMessage)
    }

    @Test
    fun `isLoading is true while saving and false afterwards`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        val gate = CompletableDeferred<Unit>()
        days.gate = gate

        val job = launch { vm.save() }
        runCurrent()
        assertTrue(vm.isLoading)

        gate.complete(Unit)
        job.join()
        assertFalse(vm.isLoading)
    }

    @Test
    fun `a successful save clears an earlier validation error`() = runTest {
        val vm = addViewModel()
        vm.save()
        assertTrue(vm.fieldErrors.isNotEmpty())

        vm.fillValidActivity()
        assertTrue(vm.save())

        assertTrue(vm.fieldErrors.isEmpty())
        assertNull(vm.errorMessage)
    }

    // ---- payer selection ----

    @Test
    fun `default payer is the current user and the member list is exposed`() = runTest {
        val vm = addViewModel()
        advanceUntilIdle()

        assertEquals("me", vm.selectedPayerId)
        assertEquals("Me", vm.selectedPayerNickname)
        assertEquals("avatar_02", vm.selectedPayerAvatarId)
        assertEquals(listOf(me, bob), vm.members.value)
    }

    @Test
    fun `default payer saves without author override`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        advanceUntilIdle()

        vm.save()

        val draft = days.lastEventDraft!!
        assertNull(draft.authorId)
        assertNull(draft.authorNickname)
        assertNull(draft.authorAvatarId)
    }

    @Test
    fun `choosing another member sets the author override in the draft`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        advanceUntilIdle()

        vm.selectPayer(bob)
        vm.save()

        val draft = days.lastEventDraft!!
        assertEquals("bob", draft.authorId)
        assertEquals("Bob", draft.authorNickname)
        assertEquals("avatar_03", draft.authorAvatarId)
    }

    @Test
    fun `choosing yourself leaves the author override null`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        advanceUntilIdle()

        vm.selectPayer(bob)
        vm.selectPayer(me)
        vm.save()

        val draft = days.lastEventDraft!!
        assertNull(draft.authorId)
        assertNull(draft.authorNickname)
        assertNull(draft.authorAvatarId)
    }

    // ---- edit mode ----

    @Test
    fun `add mode is not edit mode and saves with a null event id`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }

        vm.save()

        assertFalse(vm.isEditMode)
        assertNull(days.lastEventDraft!!.eventId)
    }

    @Test
    fun `edit mode pre-loads the event and its payer`() = runTest {
        days.setEvents("t1", date,
            listOf(
                Event(id = "other", title = "Other"),
                Event(
                    id = "e1", type = EventType.FLIGHT, time = "07:45", cost = 320.0,
                    carrier = "BA 12", departFrom = "LHR", arriveAt = "JFK",
                    title = "t", locationName = "Terminal 5",
                    authorId = "bob", authorNickname = "Bob", authorAvatarId = "avatar_03"
                )
            )
        )

        val vm = editViewModel("e1")
        advanceUntilIdle()

        assertTrue(vm.isEditMode)
        assertEquals(EventType.FLIGHT, vm.eventType)
        assertEquals("07:45", vm.time)
        assertEquals("320", vm.cost)
        assertEquals("BA 12", vm.carrier)
        assertEquals("LHR", vm.departFrom)
        assertEquals("JFK", vm.arriveAt)
        assertEquals("t", vm.title)
        assertEquals("Terminal 5", vm.locationName)
        assertEquals("bob", vm.selectedPayerId)
        assertEquals("Bob", vm.selectedPayerNickname)
        assertEquals("avatar_03", vm.selectedPayerAvatarId)
    }

    @Test
    fun `editing a train pre-loads its route fields`() = runTest {
        days.setEvents("t1", date,
            listOf(
                Event(
                    id = "e1", type = EventType.TRAIN, time = "08:10",
                    departFrom = "Paris Gare de Lyon", arriveAt = "Lyon Part-Dieu", carrier = "TGV 6611",
                    arrivalTime = "10:06", arrivesNextDay = true, booking = "QX7R2"
                )
            )
        )

        val vm = editViewModel("e1")
        advanceUntilIdle()

        assertEquals(EventType.TRAIN, vm.eventType)
        assertEquals("Paris Gare de Lyon", vm.departFrom)
        assertEquals("Lyon Part-Dieu", vm.arriveAt)
        assertEquals("TGV 6611", vm.carrier)
        assertEquals("10:06", vm.arrivalTime)
        assertTrue(vm.arrivesNextDay)
        assertEquals("QX7R2", vm.booking)
    }

    @Test
    fun `saving an edited event keeps its id and the original payer override`() = runTest {
        days.setEvents("t1", date,
            listOf(Event(id = "e1", title = "Dinner", time = "19:00", authorId = "bob", authorNickname = "Bob", authorAvatarId = "avatar_03"))
        )
        val vm = editViewModel("e1")
        advanceUntilIdle()

        assertTrue(vm.save())

        val draft = days.lastEventDraft!!
        assertEquals("e1", draft.eventId)
        assertEquals("bob", draft.authorId)
        assertEquals("Bob", draft.authorNickname)
    }

    @Test
    fun `editing an event paid by the current user leaves the author override null`() = runTest {
        days.setEvents("t1", date,
            listOf(Event(id = "e1", title = "Dinner", time = "19:00", authorId = "me", authorNickname = "Me", authorAvatarId = "avatar_02"))
        )
        val vm = editViewModel("e1")
        advanceUntilIdle()

        vm.save()

        assertNull(days.lastEventDraft!!.authorId)
        assertNull(days.lastEventDraft!!.authorNickname)
    }

    @Test
    fun `edit mode with an unknown event id leaves the form untouched`() = runTest {
        val vm = editViewModel("missing")
        advanceUntilIdle()

        assertEquals("", vm.time)
        assertEquals("me", vm.selectedPayerId)
    }

    // ---- known bugs ----

    @Test
    fun `comma followed by one or two digits is the decimal separator`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        for ((input, expected) in listOf("12,50" to 12.5, "7,5" to 7.5)) {
            vm.cost = input

            assertTrue("'$input' should be accepted", vm.save())

            assertEquals("'$input'", expected, days.lastEventDraft!!.cost, 0.0)
        }
    }

    @Test
    fun `other commas are thousands separators`() = runTest {
        val vm = addViewModel().apply { fillValidActivity() }
        for ((input, expected) in listOf("1,500" to 1500.0, "1,500.25" to 1500.25)) {
            vm.cost = input

            assertTrue("'$input' should be accepted", vm.save())

            assertEquals("'$input'", expected, days.lastEventDraft!!.cost, 0.0)
        }
    }

    @Test
    fun `single digit hour is normalised to zero padded HH colon mm`() = runTest {
        val vm = addViewModel().apply { fillValidActivity(); time = "9:30" }

        assertTrue(vm.save())

        assertEquals("09:30", days.lastEventDraft!!.time)
    }
}
