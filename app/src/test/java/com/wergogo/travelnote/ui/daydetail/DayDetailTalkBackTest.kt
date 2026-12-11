package com.wergogo.travelnote.ui.daydetail

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.data.model.Expense
import com.wergogo.travelnote.data.model.ExpenseCategory
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What TalkBack hears on the day screen: each plan as one item, and no name read twice. */
@RunWith(RobolectricTestRunner::class)
class DayDetailTalkBackTest {

    @get:Rule
    val compose = createComposeRule()

    private val bus = Event(
        id = "e1", type = EventType.BUS, time = "11:00", cost = 12.0,
        departFrom = "Cancún", arriveAt = "Tulum", carrier = "ADO 1203", arrivalTime = "13:10",
        authorNickname = "Alice", authorAvatarId = "avatar_01"
    )
    private val ruins = Event(
        id = "e2", type = EventType.ACTIVITY, time = "15:00", title = "Tulum ruins",
        locationName = "Zona Arqueológica", authorNickname = "Bob", authorAvatarId = "avatar_03"
    )
    private val tacos = Expense(
        id = "x1", category = ExpenseCategory.FOOD, amount = 11.0, description = "Tacos",
        authorNickname = "Alice", authorAvatarId = "avatar_01"
    )

    private var edited: String? = null

    private fun showDay(startSelected: List<String>? = null) {
        compose.setContent {
            TravelnoteTheme {
                DayDetailContent(
                    dateKey = "2026-06-23",
                    currency = "USD",
                    events = listOf(bus, ruins),
                    expenses = listOf(tacos),
                    notes = emptyList(),
                    onAddEvent = {},
                    onEditEvent = { edited = it },
                    onAddExpense = {},
                    onEditExpense = {},
                    onAddNote = {},
                    onDeleteEntries = {},
                    startSelected = startSelected,
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `a plan is read as one item, and tapping it opens the plan`() {
        showDay()

        compose.onNodeWithContentDescription(
            "11:00 AM, Bus, Cancún to Tulum, ADO 1203, arrives 1:10 PM, $12.00, paid by Alice"
        ).performClick()

        assertEquals("e1", edited)
    }

    @Test
    fun `a free plan says who added it, without a cost`() {
        showDay()

        compose.onNodeWithContentDescription("3:00 PM, Activity, Tulum ruins, Zona Arqueológica, by Bob").assertExists()
    }

    @Test
    fun `no code names, and avatars don't repeat the name printed beside them`() {
        showDay()

        compose.onAllNodesWithContentDescription("BUS").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("ACTIVITY").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Alice").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Bob").assertCountEquals(0)
    }

    @Test
    fun `while selecting, a plan says whether it's ticked`() {
        showDay(startSelected = listOf(EntryKeys.event("e2")))

        compose.onNodeWithContentDescription("3:00 PM", substring = true).assertIsSelected()
        compose.onNodeWithContentDescription("11:00 AM", substring = true).assertIsNotSelected()
    }

    @Test
    fun `a 24-hour phone hears the time as shown`() {
        assertEquals(
            "15:00, Activity, Tulum ruins, Zona Arqueológica, by Bob",
            stopDescription(ruins, "USD", use24Hour = true)
        )
    }
}
