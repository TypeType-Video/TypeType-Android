package dev.typetype.android.feature.player.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.typetype.android.feature.player.AutoplayCountdownState
import dev.typetype.android.feature.player.AutoplayCountdownTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutoplayCountdownOverlayTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var played = 0
    private var stayed = 0
    private var paused = 0

    @Test
    fun theNextVideoFitsTheSmallPlayerOfThePage() = assertFits(width = 360.dp, height = 202.dp, fontScale = 1f)

    @Test
    fun theNextVideoFitsTheSmallPlayerInVeryLargeText() = assertFits(width = 360.dp, height = 202.dp, fontScale = 2f)

    @Test
    fun theNextVideoFitsALandscapePhone() = assertFits(width = 800.dp, height = 360.dp, fontScale = 1f)

    @Test
    fun thePicturePlaysAndTheButtonsStayAndPause() {
        show(width = 360.dp, height = 202.dp, fontScale = 1f)

        composeRule.onNodeWithContentDescription(TITLE).assertHasClickAction().performClick()
        composeRule.onNodeWithText("Stay").performClick()
        composeRule.onNodeWithContentDescription("Pause autoplay timer").performClick()

        composeRule.runOnIdle { assertEquals(listOf(1, 1, 1), listOf(played, stayed, paused)) }
    }

    private fun assertFits(width: Dp, height: Dp, fontScale: Float) {
        show(width, height, fontScale)
        val frame = composeRule.onNodeWithTag(FRAME_TAG).fetchSemanticsNode().boundsInRoot
        val nodes = listOf(
            composeRule.onNodeWithContentDescription(TITLE),
            composeRule.onNodeWithText("Up next in 7 seconds"),
            composeRule.onNodeWithText(TITLE),
            composeRule.onNodeWithText("Stay"),
            composeRule.onNodeWithContentDescription("Pause autoplay timer"),
        )
        nodes.forEach { node ->
            node.assertIsDisplayed()
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("$bounds leaves $frame", frame.contains(bounds.topLeft) && bounds.right <= frame.right && bounds.bottom <= frame.bottom)
        }
    }

    private fun show(width: Dp, height: Dp, fontScale: Float) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                // Required: a landscape phone is wider than the upright screen these tests run on.
                Box(Modifier.requiredSize(width, height).testTag(FRAME_TAG)) {
                    AutoplayCountdownOverlay(
                        state = AutoplayCountdownState(
                            target = AutoplayCountdownTarget(
                                videoUrl = "https://example.org/watch?v=next",
                                title = TITLE,
                                thumbnailUrl = "",
                                channelName = "A channel with a rather long name",
                            ),
                            remainingSeconds = 7,
                            progress = 0.7f,
                            paused = false,
                            playNow = { played += 1 },
                            cancel = { stayed += 1 },
                            togglePause = { paused += 1 },
                        ),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    private companion object {
        const val FRAME_TAG = "frame"
        const val TITLE = "A next video whose title is long enough to need its two lines on a phone"
    }
}
