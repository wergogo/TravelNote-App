package com.wergogo.travelnote.ui.profile

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.wergogo.travelnote.ui.theme.TravelnoteTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The avatar icons are Freepik's, and their licence asks for a credit where they're used. */
@RunWith(RobolectricTestRunner::class)
class ProfileCreditsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showProfile() {
        compose.setContent {
            TravelnoteTheme {
                ProfileContent(
                    avatarId = "avatar_01",
                    editNickname = "Alice",
                    onNicknameChange = {},
                    errorMessage = null,
                    isLoading = false,
                    onAvatarEdit = {},
                    onSave = {},
                    onChangePassword = {},
                    onLogout = {},
                    onTripsClick = {},
                    versionLabel = "Travelnote 1.0.4"
                )
            }
        }
    }

    private fun node(text: String): SemanticsNode =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()

    @Test
    fun `Profile credits Freepik for the avatar icons, under the version`() {
        showProfile()

        val version = node("Travelnote 1.0.4")
        val credit = node("Avatar icons by Freepik")
        assertTrue(credit.positionInRoot.y >= version.positionInRoot.y + version.size.height)
    }
}
