package com.wergogo.travelnote.ui.daydetail

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The day screen before its entries arrive, and once it turns out to be empty. */
@RunWith(RobolectricTestRunner::class)
class DayDetailStatesTest {

    @get:Rule
    val compose = createComposeRule()

    private val progress = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    private val added = mutableListOf<String>()

    private fun showEmptyDay(loading: Boolean) {
        compose.setContent {
            TravelnoteTheme {
                DayDetailContent(
                    dateKey = "2026-06-23",
                    currency = "USD",
                    events = emptyList(),
                    expenses = emptyList(),
                    notes = emptyList(),
                    onAddEvent = { added += "plan" },
                    onEditEvent = {},
                    onAddExpense = { added += "expense" },
                    onEditExpense = {},
                    onAddNote = { added += "note" },
                    onDeleteEntries = {},
                    loading = loading,
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `while loading, the day shows progress and doesn't claim to be empty`() {
        showEmptyDay(loading = true)

        compose.onNode(progress).assertExists()
        compose.onNodeWithText("Nothing planned yet", substring = true).assertDoesNotExist()
    }

    @Test
    fun `once loaded, an empty day says so`() {
        showEmptyDay(loading = false)

        compose.onNode(progress).assertDoesNotExist()
        compose.onNodeWithText("Nothing planned yet", substring = true).assertExists()
    }

    @Test
    fun `an empty day names the dock's three buttons, and each adds its kind`() {
        showEmptyDay(loading = false)

        compose.onNodeWithText("Add a plan").performClick()
        compose.onNodeWithText("Add an expense").performClick()
        compose.onNodeWithText("Add a note").performClick()

        assertEquals(listOf("plan", "expense", "note"), added)
    }
}
