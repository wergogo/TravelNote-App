package com.wergogo.travelnote.ui.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wergogo.travelnote.data.model.Member
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The payer field: "Paid by" is its own label, and avatars are never read as extra names. */
@RunWith(RobolectricTestRunner::class)
class PayerSelectorTest {

    @get:Rule
    val compose = createComposeRule()

    private val members = listOf(
        Member(userId = "me", nickname = "Alice", avatarId = "avatar_01"),
        Member(userId = "u2", nickname = "Bob", avatarId = "avatar_03")
    )
    private var picked: Member? = null

    private fun showSelector() {
        compose.setContent {
            TravelnoteTheme {
                PayerSelector(
                    members = members,
                    selectedPayerId = "me",
                    selectedPayerNickname = "Alice",
                    onPayerSelected = { picked = it }
                )
            }
        }
    }

    @Test
    fun `the field is labelled Paid by and holds the payer`() {
        showSelector()

        compose.onNode(hasText("Paid by") and hasText("Alice")).assertExists()
    }

    @Test
    fun `choosing another member works, and no avatar is read as a name`() {
        showSelector()

        compose.onNodeWithText("Alice").performClick()
        compose.onAllNodesWithContentDescription("Alice").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Bob").assertCountEquals(0)
        compose.onNodeWithText("Bob").performClick()

        assertEquals("u2", picked?.userId)
    }
}
