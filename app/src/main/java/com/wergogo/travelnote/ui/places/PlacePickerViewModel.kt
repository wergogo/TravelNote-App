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
import java.util.Locale

/** State for the place picker: places near the phone, search results, and the phone's position. */
class PlacePickerViewModel(private val search: PlaceSearch) : ViewModel() {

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

    private var position: Pair<Double, Double>? = null
    private var searchJob: Job? = null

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
    }

    fun onPositionUnavailable(reason: String) {
        message = reason
    }

    /** Searches once typing pauses, so each keystroke doesn't spend a request. */
    fun onQueryChange(text: String) {
        query = text
        searchJob?.cancel()
        if (text.isBlank() || !canSearch) {
            results = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_PAUSE_MS)
            val here = position
            search.search(text, here?.first, here?.second)
                .onSuccess { results = it; message = null }
                .onFailure { message = "Search failed. Check your connection." }
        }
    }

    /** The phone's position, once known, so the map can open there. */
    val lastPosition: Pair<Double, Double>? get() = position

    /** A place for a pin dropped on the map: the address there, kept at the pin's own position. */
    suspend fun placeAt(lat: Double, lng: Double): Place {
        val address = if (canSearch) search.addressAt(lat, lng).getOrNull() else null
        return address?.copy(lat = lat, lng = lng, distanceMeters = null)
            ?: Place(name = coordinatesLabel(lat, lng), address = "", lat = lat, lng = lng)
    }

    /** The phone's position as a place named by its coordinates, for when no names are available. */
    fun positionPlace(): Place? = position?.let { (lat, lng) ->
        Place(name = coordinatesLabel(lat, lng), address = "", lat = lat, lng = lng)
    }

    companion object {
        const val SEARCH_PAUSE_MS = 350L
    }
}

/** "48.8462, 2.3464", with dot decimals whatever the device language. */
fun coordinatesLabel(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f, %.4f", lat, lng)
