package com.wergogo.travelnote.ui.edittrip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.TripDraft
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.ui.createtrip.TripField
import com.wergogo.travelnote.ui.createtrip.tripFieldErrors
import com.wergogo.travelnote.util.amountInputText
import com.wergogo.travelnote.util.parseAmount
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class EditTripViewModel(
    private val tripRepo: TripRepository,
    private val tripId: String
) : ViewModel() {
    var name by mutableStateOf("")
    var destination by mutableStateOf("")
    var startDate by mutableStateOf("")
    var endDate by mutableStateOf("")
    var totalBudget by mutableStateOf("")
    var currency by mutableStateOf("USD")
    var visibility by mutableStateOf(TripVisibility.OPEN)
    var coverId by mutableStateOf("cover_mountains")
    var isLoading by mutableStateOf(false)
    /** Why saving failed (the connection, the rules); a field's own problem goes in [fieldErrors]. */
    var errorMessage by mutableStateOf<String?>(null)
    /** What to fix in each field after the last save, shown at that field. */
    var fieldErrors by mutableStateOf<Map<TripField, String>>(emptyMap())
        private set
    /** True once [submit] has saved; the screen then closes. */
    var saved by mutableStateOf(false)
        private set
    private var saveJob: Job? = null

    // The trip as it loaded: anything else counts as a change.
    private fun form() = listOf(name, destination, startDate, endDate, totalBudget, currency, visibility, coverId)
    private var opened by mutableStateOf(form())

    /** True when something was changed and not saved; leaving then asks first. */
    val hasChanges: Boolean get() = !saved && form() != opened

    init {
        viewModelScope.launch {
            tripRepo.observeTrip(tripId).first()?.let { trip ->
                name = trip.name
                destination = trip.destination
                startDate = trip.startDate
                endDate = trip.endDate
                totalBudget = amountInputText(trip.totalBudget)
                currency = trip.currency
                visibility = trip.visibility
                coverId = trip.coverId
                opened = form()
            }
        }
    }

    /**
     * Saves in the ViewModel's scope, so turning the phone or leaving the screen doesn't cancel
     * it, and a second tap while saving does nothing. [saved] turns true when it worked.
     */
    fun submit() {
        if (saved || saveJob?.isActive == true) return
        saveJob = viewModelScope.launch { saved = saveChanges() }
    }

    /** A field's message goes once it's edited. */
    fun fieldEdited(field: TripField) {
        if (field in fieldErrors) fieldErrors = fieldErrors - field
    }

    suspend fun saveChanges(): Boolean {
        fieldErrors = tripFieldErrors(name, startDate, endDate, totalBudget)
        if (fieldErrors.isNotEmpty()) return false
        val budget = if (totalBudget.isBlank()) 0.0 else parseAmount(totalBudget) ?: 0.0
        isLoading = true
        errorMessage = null
        val result = tripRepo.updateTrip(
            tripId,
            TripDraft(name.trim(), destination.trim(), startDate, endDate, budget, currency, visibility, coverId)
        )
        isLoading = false
        if (result.isFailure) {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to save"
            return false
        }
        return true
    }
}
