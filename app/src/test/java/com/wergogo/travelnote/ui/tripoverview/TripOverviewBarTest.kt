package com.wergogo.travelnote.ui.tripoverview

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** The trip page's top bar: Map is there, and the trip's name joins it once the headline scrolls away. */
@RunWith(RobolectricTestRunner::class)
class TripOverviewBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val lisbon = Trip(
        id = "t1", name = "Lisbon", destination = "Portugal",
        startDate = "2026-07-01", endDate = "2026-07-12", currency = "EUR"
    )
    // A plan on every day, so the page is long enough to scroll.
    private val plans = (1..12).associate { day ->
        "2026-07-%02d".format(day) to DaySummary(events = listOf(Event(id = "e$day", time = "10:00", title = "Plan $day")))
    }
    private var mapOpened = 0

    private fun showTrip() {
        compose.setContent {
            TravelnoteTheme {
                TripOverviewContent(
                    trip = lisbon,
                    members = emptyList(),
                    spent = 0.0,
                    daySummaries = plans,
                    isOwner = true,
                    today = LocalDate.of(2026, 6, 1),
                    onDayClick = {},
                    onEditTrip = {},
                    onMembersClick = {},
                    onMapClick = { mapOpened++ },
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `Map sits in the top bar`() {
        showTrip()

        compose.onNodeWithContentDescription("Map").performClick()

        assertEquals(1, mapOpened)
    }

    @Test
    fun `the bar names the trip once the headline scrolls away`() {
        showTrip()
        // At the top only the headline names it.
        compose.onAllNodesWithText("Lisbon").assertCountEquals(1)

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(13)

        val name = compose.onNodeWithText("Lisbon").getBoundsInRoot()
        assertTrue("the name sits in the bar, at ${name.top}", name.bottom <= 64.dp)
    }
}
