package com.wergogo.travelnote.ui.places

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.wergogo.travelnote.data.model.Place
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pick on the map, with a stand-in for the real map (MapLibre can't run in Robolectric). */
@RunWith(RobolectricTestRunner::class)
class MapPickContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val inari = Place("Fushimi Inari Taisha", "Fukakusa, Fushimi-ku, Kyoto", 34.9671, 135.7727)
    private var chosen: Place? = null
    private var used: Pair<Double, Double>? = null

    private fun showMap(suggestions: List<Place> = emptyList(), chosenPlace: Place? = null) {
        compose.setContent {
            var query by remember { mutableStateOf("") }
            TravelnoteTheme {
                MapPickContent(
                    start = null,
                    query = query,
                    onQueryChange = { query = it },
                    suggestions = suggestions,
                    chosen = chosenPlace,
                    canSearch = true,
                    onChoose = { chosen = it },
                    onBack = {},
                    onUse = { lat, lng -> used = lat to lng },
                    map = { _, _, onCenter, modifier ->
                        LaunchedEffect(Unit) { onCenter(34.9675, 135.7730) }   // the map settled here
                        Box(modifier)
                    }
                )
            }
        }
    }

    @Test
    fun `the map has a search box, and choosing a suggestion moves there`() {
        showMap(suggestions = listOf(inari))

        compose.onNode(hasSetTextAction()).performTextInput("fushimi in")
        compose.onNodeWithText("Fushimi Inari Taisha").performClick()

        assertEquals(inari, chosen)
    }

    @Test
    fun `a chosen place shows above Use this spot, with how to set the exact spot`() {
        showMap(chosenPlace = inari)

        compose.onNodeWithText("Fushimi Inari Taisha").assertExists()
        compose.onNodeWithText("Move the map to set the exact spot").assertExists()
    }

    @Test
    fun `Use this spot uses where the map's centre settled`() {
        showMap()

        compose.onNodeWithText("Use this spot").performClick()

        assertEquals(34.9675 to 135.7730, used)
    }
}
