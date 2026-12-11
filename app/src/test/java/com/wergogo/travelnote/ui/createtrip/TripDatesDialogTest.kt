package com.wergogo.travelnote.ui.createtrip

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The trip's dates in one dialog, opening on the trip's own dates. */
@RunWith(RobolectricTestRunner::class)
class TripDatesDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private var picked: Pair<String, String>? = null

    private fun showDialog(start: String, end: String) {
        compose.setContent {
            TravelnoteTheme {
                TripDatesDialog(startDate = start, endDate = end, onPick = { s, e -> picked = s to e }, onDismiss = {})
            }
        }
    }

    @Test
    fun `it opens on the trip's dates, and OK keeps them`() {
        showDialog("2026-07-01", "2026-07-12")

        compose.onNodeWithText("Jul 1, 2026", substring = true, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("OK").performClick()

        assertEquals("2026-07-01" to "2026-07-12", picked)
    }

    @Test
    fun `a new trip has no dates to keep yet`() {
        showDialog("", "")

        compose.onNodeWithText("OK").assertIsNotEnabled()
    }
}
