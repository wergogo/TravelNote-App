package com.wergogo.travelnote.ui.places

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.places.PlaceSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * State for the place picker: places near the phone, search results, the phone's position, and
 * the places already saved on the trip.
 *
 * [dateKey] is the day the place is for. Only on today's page does the picker find the phone's
 * position as it opens, since that's when the places around it matter; any other day waits for
 * Near me, so planning ahead spends no location or requests.
 *
 * Search leans toward the newest place saved on that day; with none, toward the closest day that
 * has places, then toward the trip's destination (looked up once, kept in [destinationPoints]),
 * then toward the phone. On today's page, once the phone's position is known, it leans there.
 */
class PlacePickerViewModel(
    private val search: PlaceSearch,
    private val dateKey: String? = null,
    today: () -> LocalDate = { LocalDate.now() },
    loadTrip: suspend () -> TripPlaces = { TripPlaces() },
    private val destinationPoints: MutableMap<String, Pair<Double, Double>> = DestinationPoints
) : ViewModel() {

    /** True on today's page: find the position, and the places around it, as the picker opens. */
    val locatesOnOpen: Boolean = dateKey != null && dateKey == today().toString()

    /** Whether My position and Near you show: from the start on today's page, else after Near me. */
    var nearbyShown by mutableStateOf(locatesOnOpen)
        private set

    fun showNearby() {
        nearbyShown = true
    }

    var query by mutableStateOf("")
        private set
    var nearby by mutableStateOf<List<Place>>(emptyList())
        private set
    var results by mutableStateOf<List<Place>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    /** The street address at the phone's position, once looked up; null before that, or offline. */
    var positionAddress by mutableStateOf<Place?>(null)
        private set
    /** True while the address at the phone's position is being looked up. */
    var findingPositionAddress by mutableStateOf(false)
        private set

    /** Places already saved on this trip, newest first: shown before typing, picked without a search. */
    var tripPlaces by mutableStateOf<List<Place>>(emptyList())
        private set

    /** Where search looks first, as said under the box: a place's name, the destination, or "you". */
    var searchNear by mutableStateOf<String?>(null)
        private set

    private var position: Pair<Double, Double>? = null
    private var dayPlace: Place? = null
    private var destination = ""
    private var destinationTried = false
    private var searchJob: Job? = null
    // What this picker already searched for, so going back to earlier text costs no request.
    private val searched = mutableMapOf<String, List<Place>>()

    /** False without a place service (no API key): only "My position" is offered then. */
    val canSearch: Boolean get() = search.isAvailable

    init {
        viewModelScope.launch {
            val trip = try {
                loadTrip()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                TripPlaces()   // the picker still works without the trip's places
            }
            tripPlaces = recentPlaces(trip.places)
            dayPlace = dayAnchor(trip.places, dateKey)?.place
            destination = trip.destination.trim()
            updateSearchNear()
        }
    }

    fun onPosition(lat: Double, lng: Double) {
        position = lat to lng
        updateSearchNear()
        if (!canSearch) return
        viewModelScope.launch {
            isLoading = true
            search.nearby(lat, lng)
                .onSuccess { nearby = it; message = null }
                .onFailure { message = "Couldn't load places near you. Check your connection." }
            isLoading = false
        }
        // "My position" shows, and saves, the address there rather than raw coordinates.
        viewModelScope.launch {
            findingPositionAddress = true
            positionAddress = search.addressAt(lat, lng).getOrNull()?.copy(lat = lat, lng = lng, distanceMeters = null)
            findingPositionAddress = false
        }
    }

    fun onPositionUnavailable(reason: String) {
        message = reason
    }

    private fun updateSearchNear() {
        searchNear = when {
            locatesOnOpen && position != null -> "you"
            dayPlace != null -> dayPlace?.name
            destination.isNotEmpty() && canSearch -> destination
            position != null -> "you"
            else -> null
        }
    }

    /** The point search leans toward, in the order [searchNear] names it. */
    private suspend fun searchPoint(): Pair<Double, Double>? {
        val here = position
        val place = dayPlace
        return when {
            locatesOnOpen && here != null -> here
            place != null -> place.lat to place.lng
            destination.isNotEmpty() -> destinationPoint() ?: here
            else -> here
        }
    }

    private suspend fun destinationPoint(): Pair<Double, Double>? {
        destinationPoints[destination]?.let { return it }
        if (destinationTried) return null
        destinationTried = true
        val found = search.search(destination).getOrNull()?.firstOrNull() ?: return null
        return (found.lat to found.lng).also { destinationPoints[destination] = it }
    }

    /**
     * Searches once typing pauses, so each keystroke doesn't spend a request; from the second
     * letter, since two already name places in Japanese or Korean. Text searched before is answered
     * from memory.
     */
    fun onQueryChange(text: String) {
        query = text
        searchJob?.cancel()
        val words = text.trim()
        if (words.length < MIN_SEARCH_LENGTH || !canSearch) {
            results = emptyList()
            return
        }
        val key = words.lowercase(Locale.ROOT) + "|" + searchNear.orEmpty()
        searched[key]?.let { results = it; message = null; return }
        searchJob = viewModelScope.launch {
            delay(SEARCH_PAUSE_MS)
            val near = searchPoint()
            search.search(words, near?.first, near?.second)
                .onSuccess { searched[key] = it; results = it; message = null }
                .onFailure { message = "Search failed. Check your connection." }
        }
    }

    /** The place being set on the map: a search result, there to be moved to its exact spot. */
    var mapChosen by mutableStateOf<Place?>(null)
        private set

    fun chooseOnMap(place: Place) {
        mapChosen = place
    }

    fun clearMapChoice() {
        mapChosen = null
    }

    /** Where Pick on the map opens: the chosen place, else the phone, else where search leans. */
    val mapStart: Pair<Double, Double>?
        get() = mapChosen?.let { it.lat to it.lng }
            ?: position
            ?: dayPlace?.let { it.lat to it.lng }
            ?: destinationPoints[destination]

    /**
     * The place for the spot under the map's pin. Near the place chosen on the map, it keeps that
     * place's name and address at the exact spot, with no request; anywhere else, it's a dropped
     * pin, named by the address there.
     */
    suspend fun useSpot(lat: Double, lng: Double): Place {
        val chosen = mapChosen
        if (chosen != null && metersBetween(chosen.lat, chosen.lng, lat, lng) <= KEEP_NAME_WITHIN_M) {
            return chosen.copy(lat = lat, lng = lng, distanceMeters = null)
        }
        return placeAt(lat, lng)
    }

    /** A place for a pin dropped on the map: the address there, kept at the pin's own position. */
    suspend fun placeAt(lat: Double, lng: Double): Place {
        val address = if (canSearch) search.addressAt(lat, lng).getOrNull() else null
        return address?.copy(lat = lat, lng = lng, distanceMeters = null)
            ?: Place(name = coordinatesLabel(lat, lng), address = "", lat = lat, lng = lng)
    }

    /**
     * "My position" as shown: the street address there once known, else its coordinates (before
     * the lookup ends, or without a connection or a place service).
     */
    fun positionPlace(): Place? = position?.let { (lat, lng) ->
        positionAddress ?: Place(name = coordinatesLabel(lat, lng), address = "", lat = lat, lng = lng)
    }

    /**
     * The place "My position" saves: the address there, looked up now if it isn't known yet, like
     * a dropped pin. Coordinates only when there's no address to be had. Null before the position
     * is known.
     */
    suspend fun pickPosition(): Place? {
        val (lat, lng) = position ?: return null
        return positionAddress ?: placeAt(lat, lng)
    }

    companion object {
        const val SEARCH_PAUSE_MS = 350L
        const val MIN_SEARCH_LENGTH = 2
        // Moved further than this, the pin is somewhere else, not the chosen place's exact spot.
        const val KEEP_NAME_WITHIN_M = 500.0
    }
}

/** The distance between two points on the Earth, in metres. */
internal fun metersBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val h = sin((p2 - p1) / 2).pow(2) + cos(p1) * cos(p2) * sin(Math.toRadians(lng2 - lng1) / 2).pow(2)
    return 2 * 6_371_000.0 * asin(sqrt(h))
}

/** "48.8462, 2.3464", with dot decimals whatever the device language. */
fun coordinatesLabel(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f, %.4f", lat, lng)
