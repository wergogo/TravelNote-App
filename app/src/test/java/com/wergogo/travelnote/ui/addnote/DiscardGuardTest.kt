package com.wergogo.travelnote.ui.addnote

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Leaving a form with something typed asks first; with nothing typed it just leaves. */
@RunWith(RobolectricTestRunner::class)
class DiscardGuardTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var left = 0

    private fun showNote(hasChanges: Boolean) {
        compose.setContent {
            TravelnoteTheme {
                AddNoteContent(
                    text = "Bring cash",
                    onTextChange = {},
                    errorMessage = null,
                    hasChanges = hasChanges,
                    isLoading = false,
                    onSave = {},
                    onBack = { left++ }
                )
            }
        }
    }

    @Test
    fun `the back arrow asks first, and Keep editing stays`() {
        showNote(hasChanges = true)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Discard this note?").assertExists()
        compose.onNodeWithText("Keep editing").performClick()

        compose.onNodeWithText("Discard this note?").assertDoesNotExist()
        assertEquals(0, left)
    }

    @Test
    fun `the system Back asks too, and Discard leaves`() {
        showNote(hasChanges = true)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Discard").performClick()

        assertEquals(1, left)
    }

    @Test
    fun `with nothing typed, the back arrow just leaves`() {
        showNote(hasChanges = false)

        compose.onNodeWithContentDescription("Back").performClick()

        compose.onNodeWithText("Discard this note?").assertDoesNotExist()
        assertEquals(1, left)
    }
}
