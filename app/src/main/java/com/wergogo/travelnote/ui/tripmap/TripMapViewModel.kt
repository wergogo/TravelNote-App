package com.wergogo.travelnote.ui.tripmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.ui.daydetail.EntryKeys
import com.wergogo.travelnote.util.EventChronology
import com.wergogo.travelnote.util.generateDateKeys
import com.wergogo.travelnote.util.headline
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A place on the trip map: a plan or an expense that has a position. */
data class MapStop(
    val key: String,          // EntryKeys: "event:e1", "expense:x1"
    val dateKey: String,
    val time: String,         // "HH:mm" for a plan, blank for an expense
    val title: String,
    val detail: String,       // the place's name
    val lat: Double,
    val lng: Double,
    val amount: Double? = null  // set for an expense
)

/**
 * Loads the trip's places once: every plan and expense with a position, by day and then by time,
 * with expenses after the day's plans. The map is a snapshot, so it keeps no listeners open.
 */
class TripMapViewModel(
    private val tripRepo: TripRepository,
    private val dayRepo: DayRepository,
    private val tripId: String
) : ViewModel() {

    private val _trip = MutableStateFlow<Trip?>(null)
    val trip: StateFlow<Trip?> = _trip.asStateFlow()

    private val _stops = MutableStateFlow<List<MapStop>>(emptyList())
    val stops: StateFlow<List<MapStop>> = _stops.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            val trip = tripRepo.observeTrip(tripId).first()
            _trip.value = trip
            if (trip != null) {
                _stops.value = coroutineScope {
                    generateDateKeys(trip.startDate, trip.endDate).map { day ->
                        async {
                            stopsOf(
                                day,
                                dayRepo.observeEvents(tripId, day).first(),
                                dayRepo.observeExpenses(tripId, day).first()
                            )
                        }
                    }.awaitAll().flatten()
                }
            }
            _isLoading.value = false
        }
    }
}

/** One day's places: plans by time, then expenses. Entries without a position are left out. */
internal fun stopsOf(dateKey: String, events: List<Event>, expenses: List<Expense>): List<MapStop> {
    val plans = events.sortedWith(EventChronology).mapNotNull { e ->
        val lat = e.lat ?: return@mapNotNull null
        val lng = e.lng ?: return@mapNotNull null
        MapStop(EntryKeys.event(e.id), dateKey, e.time, e.headline(), e.locationName, lat, lng)
    }
    val spending = expenses.mapNotNull { x ->
        val lat = x.lat ?: return@mapNotNull null
        val lng = x.lng ?: return@mapNotNull null
        val title = x.description.ifBlank { x.category.displayName() }
        MapStop(EntryKeys.expense(x.id), dateKey, "", title, x.placeLabel, lat, lng, amount = x.amount)
    }
    return plans + spending
}
