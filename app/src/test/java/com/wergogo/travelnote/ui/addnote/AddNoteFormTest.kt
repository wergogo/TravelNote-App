package com.wergogo.travelnote.ui.addnote

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextRange
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The note form: ready to type at once, and an edited note's words arrive with the cursor after them. */
@RunWith(RobolectricTestRunner::class)
class AddNoteFormTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the note field takes focus as the form opens`() {
        compose.setContent {
            TravelnoteTheme {
                AddNoteContent(text = "", onTextChange = {}, errorMessage = null, isLoading = false, onSave = {}, onBack = {})
            }
        }

        compose.onNodeWithText("New note").assertExists()
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `a note being edited fills the field when it arrives, with the cursor at the end`() {
        var text by mutableStateOf("")
        compose.setContent {
            TravelnoteTheme {
                AddNoteContent(
                    isEditMode = true,
                    text = text,
                    onTextChange = { text = it },
                    errorMessage = null,
                    isLoading = false,
                    onSave = {},
                    onBack = {}
                )
            }
        }

        text = "Bring cash"
        compose.waitForIdle()

        compose.onNodeWithText("Edit note").assertExists()
        compose.onNode(hasSetTextAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(10)))
    }
}
