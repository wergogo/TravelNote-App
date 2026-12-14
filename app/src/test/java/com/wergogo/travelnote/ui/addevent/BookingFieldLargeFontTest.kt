package com.wergogo.travelnote.ui.addevent

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The route form's booking field on a small phone, with real text widths. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp")
class BookingFieldLargeFontTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showTrain(fontScale: Float) {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(
                LocalDensity provides Density(density, fontScale),
                LocalUse24HourClock provides false
            ) {
                TravelnoteTheme {
                    AddEventContent(
                        isEditMode = false,
                        eventType = EventType.TRAIN,
                        onEventTypeChange = {},
                        time = "08:10",
                        onTimeChange = {},
                        nowChoice = "08:10",
                        departFrom = "", onDepartFromChange = {},
                        arriveAt = "", onArriveAtChange = {},
                        carrier = "", onCarrierChange = {},
                        title = "", onTitleChange = {},
                        locationName = "",
                        cost = "", onCostChange = {},
                        errorMessage = null,
                        isLoading = false,
                        onSave = {},
                        onBack = {}
                    )
                }
            }
        }
    }

    private fun lineCount(text: String): Int {
        val node = compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        return layouts.single().lineCount
    }

    @Test
    fun `at the largest font, the booking label stays on one line inside its empty field`() {
        showTrain(fontScale = 2f)

        assertEquals(1, lineCount("Booking code or seat"))
    }

    @Test
    fun `the booking field still says it's optional`() {
        showTrain(fontScale = 1f)

        compose.onNodeWithText("Optional", useUnmergedTree = true).assertExists()
    }
}
