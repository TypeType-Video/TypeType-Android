package dev.typetype.android.feature.player.twitch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TwitchLiveLineTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theChannelIsReadAsASentenceAndCanBeFollowed() {
        var following by mutableStateOf<Boolean?>(false)
        var opened = false
        composeRule.setContent {
            TypeTypeTheme {
                TwitchLiveLine(
                    name = "Space", avatarUrl = "", category = "Just Chatting", viewers = 950, uptime = "4 h 28",
                    following = following, onOpenChannel = { opened = true }, onToggleFollow = { following = following?.not() },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Just Chatting, 950 watching, Live for 4 h 28", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Follow").performClick()
        composeRule.onNodeWithText("Following").assertIsDisplayed()
        composeRule.onNodeWithText("Space").performClick()
        assertTrue(opened)

        composeRule.runOnIdle { following = null }
        composeRule.onNodeWithText("Following").assertDoesNotExist()
    }
}
