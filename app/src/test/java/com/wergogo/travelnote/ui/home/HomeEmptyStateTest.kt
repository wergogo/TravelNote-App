package com.wergogo.travelnote.ui.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Home without trips, or without a connection: buttons inside the margins, and both ways in. */
@RunWith(RobolectricTestRunner::class)
class HomeEmptyStateTest {

    @get:Rule
    val compose = createComposeRule()

    private var created = 0
    private var joined = 0
    private var retried = 0

    private fun showHome(loadError: String? = null) {
        compose.setContent {
            TravelnoteTheme {
                HomeContent(
                    trips = emptyList(),
                    isLoading = false,
                    loadError = loadError,
                    onRetry = { retried++ },
                    onTripClick = {},
                    onCreateTrip = { created++ },
                    onJoinTrip = { joined++ },
                    onProfileClick = {}
                )
            }
        }
    }

    @Test
    fun `a new account can create a trip or join one with a code`() {
        showHome()

        compose.onNodeWithText("Create a trip").performClick()
        compose.onNodeWithContentDescription("New trip").performClick()
        // Joining is offered in the empty state and in the top bar.
        compose.onAllNodesWithText("Join with a code").assertCountEquals(2)
        compose.onAllNodesWithText("Join with a code")[0].performClick()
        compose.onAllNodesWithText("Join with a code")[1].performClick()

        assertEquals(2, created)
        assertEquals(2, joined)
    }

    @Test
    fun `the buttons keep the message's margins instead of touching the screen's edges`() {
        showHome()

        val bounds = compose.onNodeWithText("Create a trip").getBoundsInRoot()
        assertTrue("left edge ${bounds.left}", bounds.left >= 32.dp)
    }

    @Test
    fun `the error's Retry keeps the margins too`() {
        showHome(loadError = "Couldn't load your trips.")

        val retry = compose.onNodeWithText("Retry")
        assertTrue(retry.getBoundsInRoot().left >= 32.dp)
        retry.performClick()
        assertEquals(1, retried)
    }
}
