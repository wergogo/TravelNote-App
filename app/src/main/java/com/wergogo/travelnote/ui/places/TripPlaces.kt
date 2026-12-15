package com.wergogo.travelnote.ui.places

import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.repository.DayRepository
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.util.generateDateKeys
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** A place a plan or an expense of the trip was saved with: where, on which day, and when. */
data class SavedPlace(val place: Place, val dateKey: String, val savedAt: Long)

/** What the place picker knows of its trip: the destination as typed, and the places saved on it. */
data class TripPlaces(val destination: String = "", val places: List<SavedPlace> = emptyList())

/**
 * Where each trip destination was found, for this run of the app, so looking it up again costs
 * no request.
 */
object DestinationPoints : MutableMap<String, Pair<Double, Double>> by HashMap()

// "48.8462, 2.3464": what older entries saved as a place's name.
private val COORDINATES = Regex("""-?\d+(\.\d+)?, ?-?\d+(\.\d+)?""")

/** One day's places: each plan and expense with a position and a real name, not coordinates. */
internal fun savedPlacesOf(dateKey: String, events: List<Event>, expenses: List<Expense>): List<SavedPlace> {
    fun named(name: String, address: String, lat: Double?, lng: Double?): Place? {
        if (lat == null || lng == null) return null
        val label = name.trim()
        if (label.isEmpty() || label.matches(COORDINATES)) return null
        return Place(label, address, lat, lng)
    }
    val plans = events.mapNotNull { e ->
        named(e.locationName, e.placeAddress, e.lat, e.lng)?.let { SavedPlace(it, dateKey, e.createdAt) }
    }
    val spending = expenses.mapNotNull { x ->
        named(x.placeLabel, x.placeAddress, x.lat, x.lng)?.let { SavedPlace(it, dateKey, x.createdAt) }
    }
    return plans + spending
}

/** Up to [limit] of the trip's places, newest first, each once (a hotel is often saved every day). */
internal fun recentPlaces(places: List<SavedPlace>, limit: Int = 5): List<Place> =
    places.sortedByDescending { it.savedAt }
        .distinctBy { it.place.name.lowercase(Locale.ROOT) + "@" + coordinatesLabel(it.place.lat, it.place.lng) }
        .take(limit)
        .map { it.place }

/**
 * The place a search for [dateKey] should lean toward: the newest saved on that day; with none,
 * the newest of the closest day that has some, the earlier day on a tie. Null without places.
 */
internal fun dayAnchor(places: List<SavedPlace>, dateKey: String?): SavedPlace? {
    if (places.isEmpty()) return null
    val byDay = places.groupBy { it.dateKey }
    byDay[dateKey]?.let { return it.maxBy { saved -> saved.savedAt } }
    val day = dateKey?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return places.maxBy { it.savedAt }
    val closest = byDay.keys
        .mapNotNull { key -> runCatching { LocalDate.parse(key) }.getOrNull()?.let { key to it } }
        .minWithOrNull(compareBy<Pair<String, LocalDate>> { abs(ChronoUnit.DAYS.between(day, it.second)) }.thenBy { it.second })
        ?: return places.maxBy { it.savedAt }
    return byDay.getValue(closest.first).maxBy { it.savedAt }
}

/** Reads the trip's destination and every place saved on it, once. */
suspend fun loadTripPlaces(tripRepo: TripRepository, dayRepo: DayRepository, tripId: String): TripPlaces = coroutineScope {
    val trip = tripRepo.observeTrip(tripId).first() ?: return@coroutineScope TripPlaces()
    val places = generateDateKeys(trip.startDate, trip.endDate).map { day ->
        async {
            savedPlacesOf(day, dayRepo.observeEvents(tripId, day).first(), dayRepo.observeExpenses(tripId, day).first())
        }
    }.awaitAll().flatten()
    TripPlaces(trip.destination, places)
}
