package com.wergogo.travelnote.ui.home

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.data.model.Trip
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** What TalkBack hears on a trip card: one item, with no extra button and no name read twice. */
@RunWith(RobolectricTestRunner::class)
class HomeTalkBackTest {

    @get:Rule
    val compose = createComposeRule()

    private val tokyo = Trip(
        id = "t1", name = "Tokyo Adventure", destination = "Tokyo, Japan",
        startDate = "2030-08-15", endDate = "2030-08-25", coverId = "cover_city",
        memberIds = listOf("u1", "u2")
    )

    private fun showHome() {
        compose.setContent {
            TravelnoteTheme {
                HomeContent(
                    trips = listOf(tokyo),
                    isLoading = false,
                    onTripClick = {},
                    onCreateTrip = {},
                    onJoinTrip = {},
                    onProfileClick = {},
                    today = LocalDate.of(2030, 8, 8)
                )
            }
        }
    }

    @Test
    fun `the trip's pill is part of its card, not a button of its own`() {
        showHome()

        compose.onNodeWithText("Starts in 7 days").assert(hasText("Tokyo Adventure")).assert(hasClickAction())
    }

    @Test
    fun `the cover isn't read as the trip's name a second time`() {
        showHome()

        compose.onAllNodesWithContentDescription("Tokyo Adventure").assertCountEquals(0)
    }
}
