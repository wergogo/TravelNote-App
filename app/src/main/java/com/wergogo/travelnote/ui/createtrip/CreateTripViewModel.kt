package com.wergogo.travelnote.ui.createtrip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.TripDraft
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.data.repository.TripRepository
import com.wergogo.travelnote.util.parseAmount
import com.wergogo.travelnote.util.tripDatesError
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The trip form's fields that can need fixing; each message shows at its own field. */
enum class TripField { NAME, DATES, BUDGET }

/** What to fix in a trip form, worded as what to do; empty when all is well. */
internal fun tripFieldErrors(name: String, startDate: String, endDate: String, budget: String): Map<TripField, String> =
    buildMap {
        if (name.isBlank()) put(TripField.NAME, "Give the trip a name")
        tripDatesError(startDate, endDate)?.let { put(TripField.DATES, it) }
        if (budget.isNotBlank() && parseAmount(budget) == null) put(TripField.BUDGET, "Enter a budget like 2500, or leave it empty")
    }

class CreateTripViewModel(
    private val tripRepo: TripRepository
) : ViewModel() {
    var name by mutableStateOf("")
    var destination by mutableStateOf("")
    var startDate by mutableStateOf("")   // "yyyy-MM-dd"
    var endDate by mutableStateOf("")
    var totalBudget by mutableStateOf("")  // String so user can type freely
    var currency by mutableStateOf("CAD")   // most trips are planned from Canada
    var visibility by mutableStateOf(TripVisibility.OPEN)
    var coverId by mutableStateOf("cover_mountains")
    var isLoading by mutableStateOf(false)
    /** Why creating failed (the connection, the rules); a field's own problem goes in [fieldErrors]. */
    var errorMessage by mutableStateOf<String?>(null)
    /** What to fix in each field after the last try, shown at that field. */
    var fieldErrors by mutableStateOf<Map<TripField, String>>(emptyMap())
        private set
    /** The new trip's id once [submit] has created it; the screen then opens the trip. */
    var createdTripId by mutableStateOf<String?>(null)
        private set
    private var createJob: Job? = null

    // The form as it opened: anything else counts as a change.
    private fun form() = listOf(name, destination, startDate, endDate, totalBudget, currency, visibility, coverId)
    private val opened = form()

    /** True when something was changed and the trip wasn't created; leaving then asks first. */
    val hasChanges: Boolean get() = createdTripId == null && form() != opened

    /**
     * Creates the trip in the ViewModel's scope, so turning the phone doesn't cancel it, and a
     * second tap while it runs doesn't create a second trip.
     */
    fun submit() {
        if (createdTripId != null || createJob?.isActive == true) return
        createJob = viewModelScope.launch { createdTripId = createTrip() }
    }

    /** A field's message goes once it's edited. */
    fun fieldEdited(field: TripField) {
        if (field in fieldErrors) fieldErrors = fieldErrors - field
    }

    // returns tripId on success, null on failure
    suspend fun createTrip(): String? {
        fieldErrors = tripFieldErrors(name, startDate, endDate, totalBudget)
        if (fieldErrors.isNotEmpty()) return null
        val budget = if (totalBudget.isBlank()) 0.0 else parseAmount(totalBudget) ?: 0.0
        isLoading = true
        errorMessage = null
        val result = tripRepo.createTrip(
            TripDraft(name.trim(), destination.trim(), startDate, endDate, budget, currency, visibility, coverId)
        )
        isLoading = false
        return if (result.isSuccess) {
            result.getOrNull()?.id
        } else {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to create trip"
            null
        }
    }
}
