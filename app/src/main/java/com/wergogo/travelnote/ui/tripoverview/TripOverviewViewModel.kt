package com.wergogo.travelnote.ui.tripoverview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.repository.AuthRepository
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.wergogo.travelnote.util.EventChronology
import com.wergogo.travelnote.util.generateDateKeys
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

data class DaySummary(
    val events: List<Event> = emptyList(),
    val totalExpense: Double = 0.0
)

class TripOverviewViewModel(
    private val authRepo: AuthRepository,
    private val tripRepo: TripRepository,
    private val dayRepo: DayRepository,
    private val tripId: String
) : ViewModel() {

    private val _trip = MutableStateFlow<Trip?>(null)
    val trip: StateFlow<Trip?> = _trip.asStateFlow()

    private val _members = MutableStateFlow<List<Member>>(emptyList())
    val members: StateFlow<List<Member>> = _members.asStateFlow()

    private val _spent = MutableStateFlow(0.0)
    val spent: StateFlow<Double> = _spent.asStateFlow()

    private val _daySummaries = MutableStateFlow<Map<String, DaySummary>>(emptyMap())
    val daySummaries: StateFlow<Map<String, DaySummary>> = _daySummaries.asStateFlow()

    private val _tripMissing = MutableStateFlow(false)
    /** True once the trip turns out not to exist: deleted, or no longer readable by this user. */
    val tripMissing: StateFlow<Boolean> = _tripMissing.asStateFlow()

    private val _plansLoaded = MutableStateFlow(false)
    /**
     * True once every day of the trip has answered with its plans and spending, so a slow
     * connection shows progress instead of "nothing planned" and $0.00. It stays true when the
     * trip changes later, which keeps the page from flickering on every edit.
     */
    val plansLoaded: StateFlow<Boolean> = _plansLoaded.asStateFlow()

    val currentUserId: String?
        get() = authRepo.currentUserId

    private var spendingJob: Job? = null

    init {
        viewModelScope.launch {
            tripRepo.observeTrip(tripId).collect {
                _trip.value = it
                _tripMissing.value = it == null
            }
        }
        viewModelScope.launch {
            tripRepo.observeMembers(tripId).collect { _members.value = it }
        }
        viewModelScope.launch {
            _trip.filterNotNull().collect { trip ->
                spendingJob?.cancel()
                val dateKeys = generateDateKeys(trip.startDate, trip.endDate)
                if (dateKeys.isEmpty()) {
                    _spent.value = 0.0
                    _daySummaries.value = emptyMap()
                    _plansLoaded.value = true
                    return@collect
                }

                spendingJob = viewModelScope.launch {
                    // Per-day summary flows (events + expense totals)
                    val summaryFlows = dateKeys.map { dateKey ->
                        combine(
                            dayRepo.observeEvents(tripId, dateKey),
                            dayRepo.observeExpenses(tripId, dateKey)
                        ) { events, expenses ->
                            dateKey to DaySummary(
                                events = events.sortedWith(EventChronology),
                                totalExpense = expenses.sumOf { it.amount } + events.sumOf { it.cost }
                            )
                        }
                    }

                    combine(summaryFlows) { pairs ->
                        pairs.toMap()
                    }.onCompletion { cause ->
                        // A day that failed without answering ends the wait; cancelling doesn't.
                        if (cause == null) _plansLoaded.value = true
                    }.collect { summaryMap ->
                        _daySummaries.value = summaryMap
                        // totalExpense already includes event costs
                        _spent.value = summaryMap.values.sumOf { it.totalExpense }
                        _plansLoaded.value = true
                    }
                }
            }
        }
    }

    suspend fun deleteTrip(): Result<Unit> = tripRepo.deleteTrip(tripId)

    suspend fun leaveTrip(): Result<Unit> = tripRepo.leaveTrip(tripId)
}
