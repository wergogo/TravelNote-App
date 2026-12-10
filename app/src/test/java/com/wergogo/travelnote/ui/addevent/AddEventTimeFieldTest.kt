package com.wergogo.travelnote.ui.addevent

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The form's time fields: tapping opens the dial, chips for activities only, Clear for an arrival. */
@RunWith(RobolectricTestRunner::class)
class AddEventTimeFieldTest {

    @get:Rule
    val compose = createComposeRule()

    private var pickedTime: String? = null
    private var pickedArrival: String? = null
    private var cleared = false

    private fun showForm(type: EventType, time: String, arrival: String = "", use24Hour: Boolean = true) {
        compose.setContent {
            CompositionLocalProvider(LocalUse24HourClock provides use24Hour) {
                TravelnoteTheme {
                    AddEventContent(
                        isEditMode = false,
                        eventType = type,
                        onEventTypeChange = {},
                        time = time,
                        onTimeChange = { pickedTime = it },
                        nowChoice = "14:30",
                        departFrom = "", onDepartFromChange = {},
                        arriveAt = "", onArriveAtChange = {},
                        carrier = "", onCarrierChange = {},
                        title = "", onTitleChange = {},
                        locationName = "",
                        cost = "", onCostChange = {},
                        arrivalTime = arrival,
                        onArrivalTimeChange = { pickedArrival = it },
                        arrivalPickerStart = arrival.ifEmpty { "09:10" },
                        onClearArrival = { cleared = true },
                        errorMessage = null,
                        isLoading = false,
                        onSave = {},
                        onBack = {}
                    )
                }
            }
        }
    }

    @Test
    fun `tapping the time opens the dial, and OK keeps the time it opened at`() {
        showForm(EventType.ACTIVITY, time = "08:10")

        compose.onNodeWithContentDescription("Time, 08:10").performClick()
        compose.onNodeWithText("OK").performClick()

        assertEquals("08:10", pickedTime)
    }

    @Test
    fun `an activity's chips set the time in one tap, and the matching chip is ticked`() {
        showForm(EventType.ACTIVITY, time = "14:30")

        compose.onNodeWithText("Now").assertIsSelected()
        compose.onNodeWithText("19:00").performClick()

        assertEquals("19:00", pickedTime)
    }

    @Test
    fun `any other time comes from the field's dial, with no Other chip`() {
        showForm(EventType.ACTIVITY, time = "16:20")

        compose.onNodeWithText("Other…").assertDoesNotExist()
        compose.onNodeWithContentDescription("Time, 16:20").performClick()
        compose.onNodeWithText("OK").performClick()

        assertEquals("16:20", pickedTime)
    }

    @Test
    fun `on a 12-hour phone the time and chips read AM and PM`() {
        showForm(EventType.ACTIVITY, time = "08:10", use24Hour = false)

        compose.onNodeWithContentDescription("Time, 8:10 AM").assertExists()
        compose.onNodeWithText("7 PM").performClick()

        assertEquals("19:00", pickedTime)
    }

    @Test
    fun `a route gets the dial but no chips`() {
        showForm(EventType.TRAIN, time = "08:10")

        compose.onNodeWithText("Now").assertDoesNotExist()
        compose.onNodeWithContentDescription("Departs, 08:10").performClick()
        compose.onNodeWithText("OK").performClick()

        assertEquals("08:10", pickedTime)
    }

    @Test
    fun `the arrival dial opens where it's told and can clear a set arrival`() {
        showForm(EventType.TRAIN, time = "08:10", arrival = "10:06")

        compose.onNodeWithContentDescription("Arrives (optional), 10:06").performScrollTo().performClick()
        compose.onNodeWithText("Clear").performClick()

        assertTrue(cleared)
        assertNull(pickedArrival)
    }

    @Test
    fun `an unset arrival's dial offers no Clear and picks a time`() {
        showForm(EventType.TRAIN, time = "08:10")

        compose.onNodeWithContentDescription("Arrives (optional), not set").performScrollTo().performClick()
        compose.onNodeWithText("Clear").assertDoesNotExist()
        compose.onNodeWithText("OK").performClick()

        assertEquals("09:10", pickedArrival)
    }
}
