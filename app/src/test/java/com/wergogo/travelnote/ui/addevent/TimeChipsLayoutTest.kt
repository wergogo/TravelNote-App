package com.wergogo.travelnote.ui.addevent

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.data.model.EventType
import com.wergogo.travelnote.ui.components.LocalUse24HourClock
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The activity time chips with real text widths: one line where five fit, else three and two. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimeChipsLayoutTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showActivity() {
        compose.setContent {
            CompositionLocalProvider(LocalUse24HourClock provides false) {
                TravelnoteTheme {
                    AddEventContent(
                        isEditMode = false,
                        eventType = EventType.ACTIVITY,
                        onEventTypeChange = {},
                        time = "14:30",
                        onTimeChange = {},
                        nowChoice = "14:30",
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

    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().positionInRoot.y

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun `on a small phone the chips break three and two, so Other isn't alone`() {
        showActivity()

        assertEquals(top("Now"), top("12 PM"))
        assertEquals(top("7 PM"), top("Other…"))
        assertTrue(top("7 PM") > top("Now"))
    }

    @Test
    @Config(qualifiers = "w480dp-h800dp")
    fun `where all five fit, they share one line`() {
        showActivity()

        assertEquals(top("Now"), top("Other…"))
    }
}
