package com.wergogo.travelnote.ui.daydetail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.wergogo.travelnote.data.model.Note
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The day's dock: a long press on a button names it. */
@RunWith(RobolectricTestRunner::class)
class DayDockTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a long press names each of the dock's buttons`() {
        compose.setContent {
            TravelnoteTheme {
                DayDetailContent(
                    dateKey = "2026-06-23",
                    currency = "USD",
                    events = emptyList(),
                    expenses = emptyList(),
                    notes = listOf(Note(id = "n1", text = "Bring cash")),
                    onAddEvent = {},
                    onEditEvent = {},
                    onAddExpense = {},
                    onEditExpense = {},
                    onAddNote = {},
                    onDeleteEntries = {},
                    onBack = {}
                )
            }
        }

        for (name in listOf("Add a plan", "Add an expense", "Add a note")) {
            compose.onNodeWithContentDescription(name).performTouchInput { longClick() }
            compose.onNodeWithText(name).assertExists()
        }
    }
}
