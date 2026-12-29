package dev.typetype.android.feature.podcast

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.podcast.Podcast
import dev.typetype.android.feature.menu.VideoMenuScope
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue

class PodcastScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initialLoadHasAnAccessibleState() {
        showScreen(PodcastState())
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun fatalErrorKeepsTheRequestIdReviewable() {
        showScreen(
            PodcastState(
                isLoading = false,
                errorMessage = "Podcast is unavailable",
                errorRequestId = "request-podcast",
            ),
        )
        composeRule.onNodeWithText("Podcast is unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Request request-podcast").assertIsDisplayed()
    }

    @Test
    fun emptyPodcastHasAnExplicitState() {
        showEmptyPodcast(400.dp)
        composeRule.onNodeWithText("This podcast has no available episodes.").assertIsDisplayed()
    }

    @Test
    fun tabletKeepsPodcastIdentityBesideEpisodes() {
        showEmptyPodcast(1200.dp)
        val title = composeRule.onNodeWithText("Podcast").fetchSemanticsNode().boundsInRoot
        val content = composeRule.onNodeWithText("This podcast has no available episodes.")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(title.right < content.left)
    }

    @Test
    fun narrowWindowKeepsPodcastIdentityAboveEpisodes() {
        showEmptyPodcast(400.dp)
        val title = composeRule.onNodeWithText("Podcast").fetchSemanticsNode().boundsInRoot
        val content = composeRule.onNodeWithText("This podcast has no available episodes.")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(title.bottom < content.top)
    }

    private fun showEmptyPodcast(width: Dp) {
        composeRule.setContent {
            TypeTypeTheme {
                Box(Modifier.requiredWidth(width).requiredHeight(650.dp)) {
                PodcastContentGrid(
                    onNavigateBack = {},
                    state = PodcastState(isLoading = false, podcast = podcast()),
                    onPlayVideo = {},
                    onPlayQueue = { _, _, _ -> },
                    onOpenChannel = {},
                    onLoadMore = {},
                    menuScope = emptyMenuScope(),
                )
                }
            }
        }
    }

    private fun showScreen(state: PodcastState) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    PodcastScreen(
                        state = state,
                        onNavigateBack = {},
                        onPlayVideo = {},
                        onPlayQueue = { _, _, _ -> },
                        onOpenChannel = {},
                        onAction = {},
                    )
                }
            }
        }
    }

    private fun podcast() = Podcast(
        id = "podcast",
        title = "Podcast",
        url = "https://podcast.example/show",
        thumbnailUrl = "",
        uploaderName = "Channel",
        episodeCount = 0L,
        type = "playlist",
    )

    private fun emptyMenuScope() = VideoMenuScope(
        watchedUrls = emptySet(),
        blockedVideoUrls = emptySet(),
        blockedChannelUrls = emptySet(),
        blockedKeywords = emptySet(),
        liked = emptySet(),
        watchLater = emptySet(),
        onAction = { _, _ -> },
    )
}
