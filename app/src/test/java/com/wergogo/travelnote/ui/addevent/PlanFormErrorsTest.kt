package com.wergogo.travelnote.ui.addevent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A plan's problems show under their own fields, and the form scrolls to the first one. */
@RunWith(RobolectricTestRunner::class)
class PlanFormErrorsTest {

    @get:Rule
    val compose = createComposeRule()

    private var errors by mutableStateOf(emptyMap<PlanField, String>())

    private fun showTrain() {
        compose.setContent {
            TravelnoteTheme {
                AddEventContent(
                    isEditMode = false,
                    eventType = EventType.TRAIN,
                    onEventTypeChange = {},
                    time = "08:10",
                    onTimeChange = {},
                    departFrom = "", onDepartFromChange = {},
                    arriveAt = "", onArriveAtChange = {},
                    carrier = "", onCarrierChange = {},
                    title = "", onTitleChange = {},
                    locationName = "",
                    cost = "12,5,0", onCostChange = {},
                    errorMessage = null,
                    fieldErrors = errors,
                    isLoading = false,
                    onSave = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun `each problem shows under its field, which TalkBack reads as an error`() {
        showTrain()
        errors = mapOf(PlanField.FROM to "Add where it leaves from", PlanField.TO to "Add where it arrives")
        compose.waitForIdle()

        compose.onNode(hasText("From") and hasText("Add where it leaves from"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        compose.onNode(hasText("To") and hasText("Add where it arrives")).assertExists()
    }

    @Test
    fun `the form scrolls to a problem below the fold`() {
        showTrain()
        compose.onNodeWithText("Cost").assertIsNotDisplayed()

        errors = mapOf(PlanField.COST to "Enter a cost like 12.50, or leave it empty")
        compose.waitForIdle()

        compose.onNodeWithText("Enter a cost like 12.50, or leave it empty", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a time's problem is read with the time`() {
        showTrain()
        errors = mapOf(PlanField.TIME to "Choose the time on the clock")
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Departs, 8:10 AM")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Choose the time on the clock"))
    }
}
