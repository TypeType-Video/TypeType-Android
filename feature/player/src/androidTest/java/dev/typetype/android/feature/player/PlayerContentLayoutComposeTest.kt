package dev.typetype.android.feature.player

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import dev.typetype.android.feature.player.twitch.TwitchPlayerChrome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

class PlayerContentLayoutComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun wideTabletKeepsDetailsUnderVideoAndRecommendationsBesideIt() {
        setLayout(width = 1280.dp, height = 800.dp)

        val viewport = bounds(VIEWPORT_TAG)
        val details = bounds(DETAILS_TAG)

        val recommendations = bounds(RECOMMENDATIONS_TAG)
        assertTrue(viewport.bottom <= details.top)
        assertEquals(viewport.left, details.left, 1f)
        assertTrue(viewport.right <= recommendations.left)
        assertEquals(viewport.top, recommendations.top, 1f)
        assertNodeCount(PLAYER_TWO_PANE_LAYOUT_TAG, 1)
        assertNodeCount(PLAYER_SINGLE_COLUMN_LAYOUT_TAG, 0)
    }

    @Test
    fun aShortLineStaysRightUnderTheVideoOnATablet() {
        composeRule.setContent {
            Box(Modifier.requiredWidth(1280.dp).requiredHeight(800.dp)) {
                PlayerContentLayout(
                    isFullscreen = false,
                    smallestScreenWidthDp = 800,
                    viewport = { Box(it.testTag(VIEWPORT_TAG)) },
                    details = { Box(it, contentAlignment = Alignment.Center) { Box(Modifier.requiredWidth(200.dp).height(48.dp).testTag(DETAILS_TAG)) } },
                )
            }
        }

        assertEquals(bounds(VIEWPORT_TAG).bottom, bounds(DETAILS_TAG).top, 1f)
    }

    @Test
    fun landscapePhoneKeepsDetailsBelowThePlayer() {
        setLayout(width = 840.dp, height = 393.dp)

        assertNodeCount(PLAYER_SINGLE_COLUMN_LAYOUT_TAG, 1)
        assertNodeCount(PLAYER_TWO_PANE_LAYOUT_TAG, 0)
    }

    @Test
    fun smallLandscapeTabletKeepsTheVideoInsideTheScreen() {
        setLayout(width = 1007.dp, height = 450.dp, smallestScreenWidthDp = 601)

        val viewport = bounds(VIEWPORT_TAG)
        val recommendations = bounds(RECOMMENDATIONS_TAG)

        assertTrue(viewport.height < composeRule.density.run { 450.dp.toPx() })
        assertTrue(viewport.right <= recommendations.left)
        assertNodeCount(PLAYER_TWO_PANE_LAYOUT_TAG, 1)
        assertNodeCount(PLAYER_SINGLE_COLUMN_LAYOUT_TAG, 0)
    }

    @Test
    fun detailsTrackTheVideoBottomDuringPullDownTransition() {
        assertDetailsTrackVideoBottom(width = 400.dp, height = 600.dp)
    }

    @Test
    fun tabletDetailsTrackTheVideoBottomDuringPullDownTransition() {
        assertDetailsTrackVideoBottom(width = 1280.dp, height = 800.dp)
    }

    @Test
    fun portraitTabletKeepsDetailsBelowThePlayer() {
        setLayout(width = 1067.dp, height = 1440.dp)

        val viewport = bounds(VIEWPORT_TAG)
        val details = bounds(DETAILS_TAG)

        assertTrue(viewport.bottom <= details.top)
        assertNodeCount(PLAYER_SINGLE_COLUMN_LAYOUT_TAG, 1)
        assertNodeCount(PLAYER_TWO_PANE_LAYOUT_TAG, 0)
    }

    @Test
    fun fullscreenLayoutRetainsTheNativePlayerView() {
        var isFullscreen by mutableStateOf(false)
        var createdViews = 0
        lateinit var firstView: PlayerView
        lateinit var currentView: PlayerView
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(400.dp).requiredHeight(600.dp)) {
                    PlayerContentLayout(
                        isFullscreen = isFullscreen,
                        modifier = Modifier.fillMaxSize(),
                        viewport = { modifier ->
                            AndroidView(
                                factory = { context ->
                                    PlayerView(context).also {
                                        createdViews += 1
                                        if (createdViews == 1) firstView = it
                                    }
                                },
                                update = { currentView = it },
                                modifier = modifier,
                            )
                        },
                        details = { Box(it.height(300.dp)) },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, createdViews)

        composeRule.runOnIdle { isFullscreen = true }
        composeRule.waitForIdle()
        assertEquals(1, createdViews)
        assertSame(firstView, currentView)

        composeRule.runOnIdle { isFullscreen = false }
        composeRule.waitForIdle()
        assertEquals(1, createdViews)
    }

    @Test
    fun pictureInPictureShowsOnlyTheVideoAfterDetailsWereScrolled() {
        var isInPip by mutableStateOf(false)
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(400.dp).requiredHeight(600.dp)) {
                    PlayerContentLayout(
                        isFullscreen = false,
                        isInPip = isInPip,
                        modifier = Modifier.fillMaxSize(),
                        viewport = { Box(it.testTag(VIEWPORT_TAG)) },
                        details = { Box(it.height(900.dp).testTag(DETAILS_TAG)) },
                    )
                }
            }
        }

        composeRule.runOnIdle { isInPip = true }
        composeRule.waitForIdle()

        val viewport = bounds(VIEWPORT_TAG)
        assertEquals(0f, viewport.top, 1f)
        assertEquals(600.dp.value, with(composeRule.density) { viewport.height.toDp().value }, 1f)
        assertNodeCount(DETAILS_TAG, 0)
    }

    @Test
    fun theChatSitsBesideAFullscreenVideoUntilItIsHidden() {
        var shown by mutableStateOf(true)
        var isInPip by mutableStateOf(false)
        val twitch = TwitchPlayerChrome(live = true, chatShown = { shown }, onToggleChat = {})
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(840.dp).requiredHeight(393.dp)) {
                    PlayerContentLayout(
                        isFullscreen = true,
                        isInPip = isInPip,
                        twitch = twitch,
                        docked = { Box(it.testTag(CHAT_TAG)) },
                        modifier = Modifier.fillMaxSize(),
                        viewport = { Box(it.testTag(VIEWPORT_TAG)) },
                        details = { Box(it) },
                    )
                }
            }
        }

        val width = composeRule.density.run { 840.dp.toPx() }
        val chat = bounds(CHAT_TAG)
        assertEquals(bounds(VIEWPORT_TAG).right, chat.left, 1f)
        assertTrue("the video keeps most of the screen", chat.width < width * 0.4f)

        composeRule.runOnIdle { shown = false }
        composeRule.waitForIdle()
        assertNodeCount(CHAT_TAG, 0)
        assertEquals(width, bounds(VIEWPORT_TAG).width, 1f)

        composeRule.runOnIdle { shown = true; isInPip = true }
        composeRule.waitForIdle()
        assertNodeCount(CHAT_TAG, 0)
    }

    private fun setLayout(width: Dp, height: Dp, smallestScreenWidthDp: Int = minOf(width, height).value.toInt()) {
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(width).requiredHeight(height)) {
                    PlayerContentLayout(
                        isFullscreen = false,
                        smallestScreenWidthDp = smallestScreenWidthDp,
                        modifier = Modifier.fillMaxSize(),
                        viewport = { Box(it.testTag(VIEWPORT_TAG)) },
                        details = { detailsModifier ->
                            Box(detailsModifier.testTag(DETAILS_TAG)) {
                                Box(Modifier.height(600.dp))
                            }
                        },
                        recommendations = { Box(it.testTag(RECOMMENDATIONS_TAG).height(600.dp)) },
                    )
                }
            }
        }
    }

    private fun assertDetailsTrackVideoBottom(width: Dp, height: Dp) {
        var progress by mutableStateOf(0f)
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.requiredWidth(width).requiredHeight(height)) {
                    PlayerContentLayout(
                        isFullscreen = false,
                        hostTransitionProgress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        viewport = { Box(it.testTag(VIEWPORT_TAG)) },
                        details = { Box(it.height(300.dp).testTag(DETAILS_TAG)) },
                        recommendations = { Box(it.testTag(RECOMMENDATIONS_TAG)) },
                    )
                }
            }
        }

        composeRule.runOnIdle { progress = 0.5f }
        composeRule.waitForIdle()

        val viewport = bounds(VIEWPORT_TAG)
        val details = bounds(DETAILS_TAG)
        assertEquals("viewport=$viewport details=$details", viewport.bottom, details.top, 2f)
    }

    private fun bounds(tag: String) = composeRule
        .onNodeWithTag(tag)
        .fetchSemanticsNode()
        .boundsInRoot

    private fun assertNodeCount(tag: String, expected: Int) {
        val count = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size
        assertEquals(expected, count)
    }
}

private const val VIEWPORT_TAG = "player_viewport"
private const val CHAT_TAG = "player_chat"
private const val DETAILS_TAG = "player_details"
private const val RECOMMENDATIONS_TAG = "player_recommendations"
