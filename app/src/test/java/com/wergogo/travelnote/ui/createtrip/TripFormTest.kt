package com.wergogo.travelnote.ui.createtrip

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wergogo.travelnote.data.model.TripVisibility
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The trip form, as people use it. */
@RunWith(RobolectricTestRunner::class)
class TripFormTest {

    @get:Rule
    val compose = createComposeRule()

    private var visibility: TripVisibility? = null

    private fun showForm(current: TripVisibility = TripVisibility.OPEN) {
        compose.setContent {
            TravelnoteTheme {
                TripFormContent(
                    title = "New trip",
                    coverId = "cover_beach",
                    name = "Lisbon",
                    onNameChange = {},
                    destination = "Portugal",
                    onDestinationChange = {},
                    startDate = "2026-07-01",
                    onStartDateClick = {},
                    endDate = "2026-07-12",
                    onEndDateClick = {},
                    totalBudget = "",
                    onTotalBudgetChange = {},
                    currency = "EUR",
                    onCurrencyChange = {},
                    visibility = current,
                    onVisibilityChange = { visibility = it },
                    errorMessage = null,
                    isLoading = false,
                    buttonText = "Create trip",
                    onSubmit = {},
                    onCoverClick = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `one switch says who can join, and turning it off makes the trip private`() {
        showForm(TripVisibility.OPEN)

        compose.onNodeWithText("Others can join with the code", substring = true).performScrollTo().assertIsOn().performClick()

        assertEquals(TripVisibility.LOCKED, visibility)
    }

    @Test
    fun `a private trip's switch is off, and turning it on opens it`() {
        showForm(TripVisibility.LOCKED)

        compose.onNodeWithText("Others can join with the code", substring = true).performScrollTo().assertIsOff().performClick()

        assertEquals(TripVisibility.OPEN, visibility)
    }
}
