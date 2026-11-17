package com.wergogo.travelnote.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.data.repository.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class HomeViewModel(
    private val tripRepo: TripRepository
) : ViewModel() {

    private val _trips = MutableStateFlow<List<Trip>>(emptyList())
    val trips: StateFlow<List<Trip>> = _trips.asStateFlow()

    val isLoading = MutableStateFlow(true)

    /** Set when the trips can't be loaded, so the screen shows a message instead of spinning. */
    val loadError = MutableStateFlow<String?>(null)

    // Declared before init so the first launch's job isn't reset by a later initializer.
    private var tripsJob: Job? = null

    init {
        // Backfill join-code records for trips created before 1.0.2 (no-op after the first run).
        viewModelScope.launch { tripRepo.ensureJoinCodes() }
        observeTrips()
    }

    /** Called from the error message's Retry button. */
    fun retry() {
        loadError.value = null
        isLoading.value = true
        observeTrips()
    }

    private fun observeTrips() {
        tripsJob?.cancel()
        tripsJob = viewModelScope.launch {
            tripRepo.observeMyTrips()
                .catch {
                    loadError.value = "Couldn't load your trips. Check your connection and try again."
                    isLoading.value = false
                }
                .collect { list ->
                    _trips.value = list
                    loadError.value = null
                    isLoading.value = false
                }
        }
    }
}
