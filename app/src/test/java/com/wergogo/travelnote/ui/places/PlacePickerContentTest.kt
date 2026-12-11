package com.wergogo.travelnote.ui.places

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The place list: My position with its address, and a typed name for plans. */
@RunWith(RobolectricTestRunner::class)
class PlacePickerContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var typed: String? = null
    private var pickedPosition = false

    private fun showPicker(
        query: String = "",
        canSearch: Boolean = true,
        position: Place? = null,
        finding: Boolean = false,
        typedNames: Boolean = false
    ) {
        compose.setContent {
            TravelnoteTheme {
                PlacePickerContent(
                    query = query,
                    onQueryChange = {},
                    canSearch = canSearch,
                    places = emptyList(),
                    showingNearby = query.isBlank(),
                    isLoading = false,
                    message = null,
                    positionPlace = position,
                    onPick = {},
                    findingPositionAddress = finding,
                    onPickPosition = { pickedPosition = true },
                    onUseTyped = if (typedNames) ({ typed = it }) else null,
                    onDismiss = {}
                )
            }
        }
    }

    @Test
    fun `my position shows the address there, and picking it asks for it`() {
        showPicker(position = Place("5 Rue Soufflot", "75005 Paris", 48.8462, 2.3464))

        compose.onNodeWithText("5 Rue Soufflot, 75005 Paris").assertExists()
        compose.onNodeWithText("My position").performClick()

        assertTrue(pickedPosition)
    }

    @Test
    fun `while the address is looked up, my position says so instead of showing coordinates`() {
        showPicker(position = Place("48.8462, 2.3464", "", 48.8462, 2.3464), finding = true)

        compose.onNodeWithText("Finding the address…").assertExists()
        compose.onNodeWithText("48.8462, 2.3464").assertDoesNotExist()
    }

    @Test
    fun `a plan can use the typed name without a pin, even without a place service`() {
        showPicker(query = "Grandma's house", canSearch = false, typedNames = true)

        compose.onNodeWithText("Use “Grandma's house”").performClick()

        assertEquals("Grandma's house", typed)
    }

    @Test
    fun `an expense isn't offered a typed name`() {
        showPicker(query = "Grandma's house")

        compose.onNodeWithText("Use “Grandma's house”").assertDoesNotExist()
    }
}
