package com.wergogo.travelnote.ui.addnote

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wergogo.travelnote.TravelNoteApplication
import com.wergogo.travelnote.ui.components.AppTopBar
import com.wergogo.travelnote.ui.components.FormSaveBar
import com.wergogo.travelnote.ui.components.rememberDiscardGuard
import com.wergogo.travelnote.ui.components.supportingError
import com.wergogo.travelnote.ui.theme.TravelnoteTheme

@Composable
fun AddNoteSheet(
    tripId: String,
    dateKey: String,
    noteId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as TravelNoteApplication
    val vm: AddNoteViewModel = viewModel(key = "$tripId/$dateKey/${noteId ?: "new"}") {
        AddNoteViewModel(app.container.dayRepository, tripId, dateKey, noteId)
    }
    LaunchedEffect(vm.saved) { if (vm.saved) onSaved() }

    AddNoteContent(
        isEditMode = vm.isEditMode,
        text = vm.text,
        onTextChange = { vm.text = it; vm.textEdited() },
        errorMessage = vm.errorMessage,
        textError = vm.textError,
        hasChanges = vm.hasChanges,
        isLoading = vm.isLoading,
        onSave = vm::submit,
        onBack = onBack
    )
}

/**
 * Writing a note, or changing one ([isEditMode]). The field takes focus so the keyboard comes up
 * at once, starts sentences with a capital, and grows with the text.
 */
@Composable
internal fun AddNoteContent(
    isEditMode: Boolean = false,
    text: String,
    onTextChange: (String) -> Unit,
    errorMessage: String?,
    textError: String? = null,
    hasChanges: Boolean = false,         // leaving then asks first
    isLoading: Boolean,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val leave = rememberDiscardGuard(hasChanges, if (isEditMode) "Discard your changes?" else "Discard this note?", onBack)
    // The field keeps its own cursor. A note being edited can arrive after the form opens; its
    // text then replaces the empty field with the cursor at the end, ready to add to.
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    LaunchedEffect(text) {
        if (text != field.text) field = TextFieldValue(text, TextRange(text.length))
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(
        topBar = { AppTopBar(if (isEditMode) "Edit note" else "New note", onBack = leave) },
        // Save stays in reach under the note, above the keyboard.
        bottomBar = { FormSaveBar("Save note", onSave, enabled = !isLoading, errorMessage = errorMessage) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = field,
                onValueChange = {
                    field = it
                    onTextChange(it.text)
                },
                label = { Text("Note") },
                placeholder = { Text("Write a note…") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                isError = textError != null,
                supportingText = supportingError(textError),
                minLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddNoteSheetPreview() {
    TravelnoteTheme {
        AddNoteContent(
            text = "Had an amazing time at the Eiffel Tower today! The view from the top was breathtaking.",
            onTextChange = {},
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddNoteSheetEmptyPreview() {
    TravelnoteTheme {
        AddNoteContent(
            text = "",
            onTextChange = {},
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditNotePreview() {
    TravelnoteTheme {
        AddNoteContent(
            isEditMode = true,
            text = "Bring cash for the colectivo back. The last one leaves the ruins at 5 PM, " +
                "and drivers don't take cards.\n\nAsk the hotel for small change in the morning.",
            onTextChange = {},
            errorMessage = null,
            isLoading = false,
            onSave = {},
            onBack = {}
        )
    }
}
