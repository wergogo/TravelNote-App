package com.wergogo.travelnote.ui.addnote

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wergogo.travelnote.data.model.NoteDraft
import com.wergogo.travelnote.data.repository.DayRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AddNoteViewModel(
    private val dayRepo: DayRepository,
    private val tripId: String,
    private val dateKey: String,
    private val editNoteId: String? = null   // null = writing a new note
) : ViewModel() {

    var text by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    /** True once [submit] has saved; the screen then closes. */
    var saved by mutableStateOf(false)
        private set
    private var saveJob: Job? = null

    val isEditMode: Boolean get() = editNoteId != null

    init {
        // Editing: start from the note's words.
        if (editNoteId != null) {
            viewModelScope.launch {
                dayRepo.observeNotes(tripId, dateKey).first()
                    .find { it.id == editNoteId }
                    ?.let { text = it.text }
            }
        }
    }

    /**
     * Saves in the ViewModel's scope, so turning the phone or leaving the screen doesn't cancel
     * it, and a second tap while saving does nothing. [saved] turns true when it worked.
     */
    fun submit() {
        if (saved || saveJob?.isActive == true) return
        saveJob = viewModelScope.launch { saved = save() }
    }

    suspend fun save(): Boolean {
        if (text.isBlank()) { errorMessage = "Note cannot be empty"; return false }
        isLoading = true
        errorMessage = null
        val result = dayRepo.addNote(tripId, dateKey, NoteDraft(text.trim(), noteId = editNoteId))
        isLoading = false
        if (result.isFailure) {
            errorMessage = result.exceptionOrNull()?.message ?: "Failed to save note"
            return false
        }
        return true
    }
}
