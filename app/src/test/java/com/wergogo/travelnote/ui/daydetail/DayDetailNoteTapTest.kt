package com.wergogo.travelnote.ui.daydetail

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.Note
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A note on the day screen opens for editing when tapped, like plans and expenses. */
@RunWith(RobolectricTestRunner::class)
class DayDetailNoteTapTest {

    @get:Rule
    val compose = createComposeRule()

    private var opened: String? = null

    private fun showDay(startSelected: List<String>? = null) {
        compose.setContent {
            TravelnoteTheme {
                DayDetailContent(
                    dateKey = "2026-06-23",
                    currency = "USD",
                    events = emptyList(),
                    expenses = emptyList(),
                    notes = listOf(Note(id = "n1", text = "Bring cash", authorNickname = "Alice")),
                    onAddEvent = {},
                    onEditEvent = {},
                    onAddExpense = {},
                    onEditExpense = {},
                    onAddNote = {},
                    onDeleteEntries = {},
                    onEditNote = { opened = it },
                    startSelected = startSelected,
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `tapping a note opens it`() {
        showDay()

        compose.onNodeWithText("Bring cash", substring = true).performClick()

        assertEquals("n1", opened)
    }

    @Test
    fun `while selecting, tapping a note ticks it instead`() {
        showDay(startSelected = emptyList())

        compose.onNodeWithText("Bring cash", substring = true).performClick()

        compose.onNodeWithText("Bring cash", substring = true).assertIsSelected()
        assertNull(opened)
    }
}
