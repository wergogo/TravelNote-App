package com.wergogo.travelnote.ui.tripoverview

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.wergogo.travelnote.data.model.Event
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The trip page's day rows at the largest font: there's no room for a date column beside the
 * plans, so the date goes on top and each plan's time sits above its name.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1600dp")
class TripOverviewLargeFontTest {

    @get:Rule
    val compose = createComposeRule()

    private val rome = Trip(
        id = "t1", name = "Rome", destination = "Italy",
        startDate = "2026-05-01", endDate = "2026-05-03", totalBudget = 900.0, currency = "USD"
    )
    private val days = mapOf(
        "2026-05-01" to DaySummary(events = listOf(Event(id = "e1", time = "09:30", title = "Colosseum tour")))
    )

    private fun show(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                TravelnoteTheme {
                    TripOverviewContent(
                        trip = rome,
                        members = emptyList(),
                        spent = 0.0,
                        daySummaries = days,
                        isOwner = true,
                        today = LocalDate.of(2026, 4, 1),
                        onDayClick = {},
                        onEditTrip = {},
                        onMembersClick = {},
                        onBack = {}
                    )
                }
            }
        }
    }

    private fun node(text: String): SemanticsNode =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()

    private fun SemanticsNode.top() = positionInRoot.y
    private fun SemanticsNode.bottom() = positionInRoot.y + size.height
    private fun SemanticsNode.right() = positionInRoot.x + size.width

    @Test
    fun `at the largest font, a plan's name sits under its time`() {
        show(fontScale = 2f)

        assertTrue(node("Colosseum tour").top() >= node("9:30 AM").bottom())
    }

    @Test
    fun `at the largest font, the date sits above the plans`() {
        show(fontScale = 2f)

        assertTrue(node("9:30 AM").top() >= node("05/01").bottom())
    }

    @Test
    fun `at 150 percent the rows stack too`() {
        show(fontScale = 1.5f)

        assertTrue(node("Colosseum tour").top() >= node("9:30 AM").bottom())
    }

    @Test
    fun `at the usual size, the name shares its time's line, beside the date`() {
        show(fontScale = 1f)

        val time = node("9:30 AM")
        assertTrue(node("Colosseum tour").top() < time.bottom())
        assertTrue(time.positionInRoot.x >= node("05/01").right())
    }
}
