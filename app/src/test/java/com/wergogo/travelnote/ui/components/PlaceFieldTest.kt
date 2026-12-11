package com.wergogo.travelnote.ui.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The place field on both forms: tap to choose, ✕ to remove. */
@RunWith(RobolectricTestRunner::class)
class PlaceFieldTest {

    @get:Rule
    val compose = createComposeRule()

    private var chosen = 0
    private var cleared = 0

    private fun showField(name: String, address: String = "") {
        compose.setContent {
            TravelnoteTheme {
                PlaceField(name = name, address = address, onChoose = { chosen++ }, onClear = { cleared++ })
            }
        }
    }

    @Test
    fun `without a place, tapping the field chooses one, and there's nothing to remove`() {
        showField(name = "")

        compose.onNodeWithText("Place (optional)").performClick()

        assertEquals(1, chosen)
        compose.onNodeWithContentDescription("Remove place").assertDoesNotExist()
    }

    @Test
    fun `a place shows its name and address, taps change it and the cross removes it`() {
        showField(name = "Le Comptoir", address = "5 Rue Soufflot, Paris")

        compose.onNodeWithText("5 Rue Soufflot, Paris", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Le Comptoir", useUnmergedTree = true).performClick()
        compose.onNodeWithContentDescription("Remove place").performClick()

        assertEquals(1, chosen)
        assertEquals(1, cleared)
    }
}
