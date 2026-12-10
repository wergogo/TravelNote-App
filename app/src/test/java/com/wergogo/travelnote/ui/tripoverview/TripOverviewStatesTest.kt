package com.wergogo.travelnote.ui.tripoverview

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** The trip page before its days answer: progress, not "nothing planned" and $0.00. */
@RunWith(RobolectricTestRunner::class)
class TripOverviewStatesTest {

    @get:Rule
    val compose = createComposeRule()

    private val progress = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
    private val rome = Trip(
        id = "t1", name = "Rome", destination = "Italy",
        startDate = "2026-05-01", endDate = "2026-05-03", totalBudget = 900.0, currency = "USD"
    )

    private fun showTrip(
        trip: Trip?,
        plansLoaded: Boolean,
        summaries: Map<String, DaySummary> = emptyMap(),
        spent: Double = 0.0
    ) {
        compose.setContent {
            TravelnoteTheme {
                TripOverviewContent(
                    trip = trip,
                    members = emptyList(),
                    spent = spent,
                    daySummaries = summaries,
                    isOwner = true,
                    today = LocalDate.of(2026, 4, 1),
                    plansLoaded = plansLoaded,
                    onDayClick = {},
                    onEditTrip = {},
                    onMembersClick = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `before the trip arrives, the page shows progress`() {
        showTrip(trip = null, plansLoaded = false)

        compose.onNode(progress).assertExists()
    }

    @Test
    fun `before the days answer, the name shows but not the spending or the days`() {
        showTrip(rome, plansLoaded = false)

        compose.onNodeWithText("Rome").assertExists()
        compose.onNode(progress).assertExists()
        compose.onNodeWithText("$0.00").assertDoesNotExist()
        compose.onNodeWithText("nothing planned", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the meter says what's left of the budget`() {
        showTrip(rome, plansLoaded = true, spent = 300.0)

        compose.onNodeWithText("$600.00 left").assertExists()
    }

    @Test
    fun `over budget is said in words, not by colour alone`() {
        showTrip(rome, plansLoaded = true, spent = 1100.0)

        compose.onNodeWithText("$200.00 over").assertExists()
    }

    @Test
    fun `a trip with no plans says how to start`() {
        showTrip(rome, plansLoaded = true)

        compose.onNodeWithText("Tap a day to add plans").assertExists()
    }

    @Test
    fun `the hint goes once there's a plan`() {
        val plans = mapOf("2026-05-02" to DaySummary(events = listOf(Event(id = "e1", time = "10:00", title = "Colosseum"))))
        showTrip(rome, plansLoaded = true, summaries = plans)

        compose.onNodeWithText("Tap a day to add plans").assertDoesNotExist()
    }

    @Test
    fun `once the days answer, the spending and the days show`() {
        showTrip(rome, plansLoaded = true)

        compose.onNode(progress).assertDoesNotExist()
        compose.onNodeWithText("$0.00").assertExists()
        compose.onNodeWithText("nothing planned", substring = true).assertExists()
    }
}
