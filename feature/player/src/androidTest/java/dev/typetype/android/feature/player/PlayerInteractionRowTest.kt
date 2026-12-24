package dev.typetype.android.feature.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlayerInteractionRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fiveActionsFitANarrowPhoneWithFullTouchTargets() {
        setActions(320.dp)

        listOf("Like, 1.2K likes", "Dislike", "Save", "Download", "Share").forEach { label ->
            composeRule.onNodeWithContentDescription(label).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
        composeRule.onAllNodesWithTag(PLAYER_ACTION_WORD_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun wideWindowNamesEveryAction() {
        setActions(840.dp)

        composeRule.onAllNodesWithTag(PLAYER_ACTION_WORD_TAG, useUnmergedTree = true).assertCountEquals(5)
    }

    @Test
    fun saveOpensThePicker() {
        val opened = AtomicBoolean(false)
        setActions(360.dp) { opened.set(true) }

        composeRule.onNodeWithContentDescription("Save").performClick()

        assertTrue(opened.get())
    }

    private fun setActions(width: Dp, onSave: () -> Unit = {}) {
        composeRule.setContent {
            TypeTypeTheme {
                Box(Modifier.requiredWidth(width)) {
                    PlayerInteractionRow(
                        isLiked = false,
                        isDisliked = false,
                        likeCount = 1_200,
                        dislikeCount = -1,
                        isSaved = false,
                        shareUrl = "/watch?v=test",
                        onToggleLike = {},
                        onToggleDislike = {},
                        onSave = onSave,
                        onDownload = {},
                    )
                }
            }
        }
    }
}
