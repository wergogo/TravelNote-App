package com.wergogo.travelnote.ui.daydetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Day
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.Note
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.util.EventChronology
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

class DayDetailViewModel(
    private val tripRepo: TripRepository,
    private val dayRepo: DayRepository,
    private val tripId: String,
    private val dateKey: String
) : ViewModel() {

    private val _trip = MutableStateFlow<Trip?>(null)
    val trip: StateFlow<Trip?> = _trip.asStateFlow()

    private val _day = MutableStateFlow(Day())
    val day: StateFlow<Day> = _day.asStateFlow()

    private val _events = MutableStateFlow<List<Event>>(emptyList())
    val events: StateFlow<List<Event>> = _events.asStateFlow()

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _tripMissing = MutableStateFlow(false)
    /** True once the trip turns out not to exist: deleted, or no longer readable by this user. */
    val tripMissing: StateFlow<Boolean> = _tripMissing.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /**
     * True once the day's plans, expenses and notes have each answered, so a slow connection
     * shows progress instead of "Nothing planned yet". A list that fails without answering
     * counts as answered, empty.
     */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private val answeredKinds = mutableSetOf<String>()

    private fun answered(kind: String) {
        answeredKinds += kind
        if (answeredKinds.size == 3) _loaded.value = true
    }

    init {
        viewModelScope.launch {
            tripRepo.observeTrip(tripId).collect {
                _trip.value = it
                _tripMissing.value = it == null
            }
        }
        viewModelScope.launch { dayRepo.observeDay(tripId, dateKey).collect { _day.value = it } }
        // Firestore returns events in the order they were added; show them by time of day.
        viewModelScope.launch {
            dayRepo.observeEvents(tripId, dateKey)
                .onCompletion { if (it == null) answered(EntryKeys.EVENT) }
                .collect { _events.value = it.sortedWith(EventChronology); answered(EntryKeys.EVENT) }
        }
        viewModelScope.launch {
            dayRepo.observeExpenses(tripId, dateKey)
                .onCompletion { if (it == null) answered(EntryKeys.EXPENSE) }
                .collect { _expenses.value = it; answered(EntryKeys.EXPENSE) }
        }
        viewModelScope.launch {
            dayRepo.observeNotes(tripId, dateKey)
                .onCompletion { if (it == null) answered(EntryKeys.NOTE) }
                .collect { _notes.value = it; answered(EntryKeys.NOTE) }
        }
    }

    private val _deleteMessage = MutableStateFlow<String?>(null)
    /** Why the last delete didn't fully work; null when it did. */
    val deleteMessage: StateFlow<String?> = _deleteMessage.asStateFlow()

    /**
     * Deletes the selected entries, keyed by [EntryKeys]. It runs in the ViewModel's scope, so
     * turning the phone mid-delete doesn't cancel it, and a failure is reported in [deleteMessage].
     */
    fun deleteEntries(keys: Collection<String>) {
        viewModelScope.launch {
            val failed = keys.count { key -> deleteEntry(key).isFailure }
            _deleteMessage.value = when (failed) {
                0 -> null
                keys.size -> "Couldn't delete that. Check your connection and try again."
                else -> "Couldn't delete $failed of ${keys.size} entries. Check your connection and try again."
            }
        }
    }

    fun clearDeleteMessage() {
        _deleteMessage.value = null
    }

    private suspend fun deleteEntry(key: String): Result<Unit> {
        val id = key.substringAfter(':')
        return when (key.substringBefore(':')) {
            EntryKeys.EVENT -> dayRepo.deleteEvent(tripId, dateKey, id)
            EntryKeys.EXPENSE -> dayRepo.deleteExpense(tripId, dateKey, id)
            EntryKeys.NOTE -> dayRepo.deleteNote(tripId, dateKey, id)
            else -> Result.failure(IllegalArgumentException("Unknown entry $key"))
        }
    }
}

/** Keys that let one selection hold a day's events, expenses and notes: "event:e1", "note:n1". */
object EntryKeys {
    const val EVENT = "event"
    const val EXPENSE = "expense"
    const val NOTE = "note"

    fun event(id: String) = "$EVENT:$id"
    fun expense(id: String) = "$EXPENSE:$id"
    fun note(id: String) = "$NOTE:$id"
}
