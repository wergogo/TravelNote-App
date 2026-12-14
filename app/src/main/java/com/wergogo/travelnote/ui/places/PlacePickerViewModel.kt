package com.wergogo.travelnote.ui.places

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.data.places.PlaceSearch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/**
 * State for the place picker: places near the phone, search results, and the phone's position.
 * [dateKey] is the day the place is for: only on today's page does the picker find the phone's
 * position as it opens, since that's when the places around it matter. Any other day waits for
 * Near me, so planning ahead spends no location or requests.
 */
class PlacePickerViewModel(
    private val search: PlaceSearch,
    dateKey: String? = null,
    today: () -> LocalDate = { LocalDate.now() }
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

    private var position: Pair<Double, Double>? = null
    private var searchJob: Job? = null
    // What this picker already searched for, so going back to earlier text costs no request.
    private val searched = mutableMapOf<String, List<Place>>()

    /** False without a place service (no API key): only "My position" is offered then. */
    val canSearch: Boolean get() = search.isAvailable

    fun onPosition(lat: Double, lng: Double) {
        position = lat to lng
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
        val near = position
        val key = searchKey(words, near)
        searched[key]?.let { results = it; message = null; return }
        searchJob = viewModelScope.launch {
            delay(SEARCH_PAUSE_MS)
            search.search(words, near?.first, near?.second)
                .onSuccess { searched[key] = it; results = it; message = null }
                .onFailure { message = "Search failed. Check your connection." }
        }
    }

    private fun searchKey(words: String, near: Pair<Double, Double>?): String =
        words.lowercase(Locale.ROOT) + "|" + (near?.let { (lat, lng) -> coordinatesLabel(lat, lng) } ?: "")

    /** The phone's position, once known, so the map can open there. */
    val lastPosition: Pair<Double, Double>? get() = position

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
    }
}

/** "48.8462, 2.3464", with dot decimals whatever the device language. */
fun coordinatesLabel(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f, %.4f", lat, lng)
