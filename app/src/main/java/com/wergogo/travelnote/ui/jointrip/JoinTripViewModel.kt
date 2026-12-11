package com.wergogo.travelnote.ui.jointrip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.repository.TripRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class JoinTripViewModel(
    private val tripRepo: TripRepository
) : ViewModel() {
    var joinCode by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    /** The joined trip's id once [submit] has worked; the screen then opens the trip. */
    var joinedTripId by mutableStateOf<String?>(null)
        private set
    private var joinJob: Job? = null

    fun onCodeChange(v: String) {
        joinCode = v.uppercase().take(6)
        errorMessage = null
    }

    /** Joins in the ViewModel's scope, so turning the phone doesn't cancel it; a second tap waits. */
    fun submit() {
        if (joinedTripId != null || joinJob?.isActive == true) return
        joinJob = viewModelScope.launch { joinedTripId = joinTrip() }
    }

    // returns tripId on success, null on failure
    suspend fun joinTrip(): String? {
        if (joinCode.length != 6) { errorMessage = "Enter a 6-character code"; return null }
        isLoading = true
        errorMessage = null
        val result = tripRepo.joinTrip(joinCode)
        isLoading = false
        return if (result.isSuccess) {
            result.getOrNull()
        } else {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to join trip"
            null
        }
    }
}
