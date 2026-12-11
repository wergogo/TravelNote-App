package com.wergogo.travelnote.ui.addevent

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Save stays pinned under a long form, in reach without scrolling. */
@RunWith(RobolectricTestRunner::class)
class SaveInReachTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a long route form keeps Save on screen, with a failed save's message above it`() {
        var saves = 0
        compose.setContent {
            TravelnoteTheme {
                AddEventContent(
                    isEditMode = false,
                    eventType = EventType.TRAIN,
                    onEventTypeChange = {},
                    time = "08:10",
                    onTimeChange = {},
                    departFrom = "Paris", onDepartFromChange = {},
                    arriveAt = "Lyon", onArriveAtChange = {},
                    carrier = "", onCarrierChange = {},
                    title = "", onTitleChange = {},
                    locationName = "",
                    cost = "", onCostChange = {},
                    errorMessage = "Couldn't save. Check your connection.",
                    isLoading = false,
                    onSave = { saves++ },
                    onBack = {}
                )
            }
        }

        compose.onNodeWithText("Couldn't save. Check your connection.").assertIsDisplayed()
        compose.onNodeWithText("Save plan").assertIsDisplayed().performClick()

        assertEquals(1, saves)
    }
}
