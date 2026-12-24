package dev.typetype.android.feature.publicplaylist

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.search.SearchPlaylist
import dev.typetype.android.feature.menu.VideoMenuScope
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class PublicPlaylistScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initialLoadHasAnAccessibleState() {
        showScreen(PublicPlaylistState())
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun fatalErrorKeepsTheRequestIdReviewable() {
        showScreen(
            PublicPlaylistState(
                isLoading = false,
                errorMessage = "Playlist is unavailable",
                errorRequestId = "request-playlist",
            ),
        )
        composeRule.onNodeWithText("Playlist is unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Request request-playlist").assertIsDisplayed()
    }

    @Test
    fun emptyPlaylistHasAnExplicitState() {
        showEmptyPlaylist(400.dp)
        composeRule.onNodeWithText("This playlist has no available videos.").assertIsDisplayed()
    }

    @Test
    fun tabletKeepsPlaylistIdentityBesideItsContent() {
        showEmptyPlaylist(1200.dp)
        val title = composeRule.onNodeWithText("Playlist").fetchSemanticsNode().boundsInRoot
        val content = composeRule.onNodeWithText("This playlist has no available videos.")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(title.right < content.left)
    }

    @Test
    fun narrowWindowKeepsPlaylistIdentityAboveItsContent() {
        showEmptyPlaylist(400.dp)
        val title = composeRule.onNodeWithText("Playlist").fetchSemanticsNode().boundsInRoot
        val content = composeRule.onNodeWithText("This playlist has no available videos.")
            .fetchSemanticsNode().boundsInRoot
        assertTrue(title.bottom < content.top)
    }

    @Test
    fun aWholePlaylistSaysHowManyVideosItHoldsAndHowLongTheyRun() {
        showPlaylist(PublicPlaylistState(isLoading = false, playlist = playlist(), videos = listOf(video("a", 3_000), video("b", 900))))
        composeRule.onNodeWithText("2 videos · 1 h 5 min").assertIsDisplayed()
        composeRule.onNodeWithText("Play").assertIsEnabled()
    }

    @Test
    fun aPlaylistStillLoadingKeepsToTheCountItWasGiven() {
        val state = PublicPlaylistState(
            isLoading = false,
            playlist = playlist().copy(streamCount = 84L),
            videos = listOf(video("a", 3_000)),
            nextPage = "next",
        )
        showPlaylist(state)
        composeRule.onNodeWithText("84 videos").assertIsDisplayed()
    }

    @Test
    fun theBookmarkSavesThePlaylist() {
        var toggled = 0
        showPlaylist(PublicPlaylistState(isLoading = false, playlist = playlist(), canSave = true), onToggleSaved = { toggled++ })
        composeRule.onNodeWithContentDescription("Save playlist").performClick()
        assertEquals(1, toggled)
    }

    @Test
    fun withoutAnAccountTheBookmarkGivesWayToAnExplanation() {
        showEmptyPlaylist(400.dp)
        composeRule.onNodeWithContentDescription("Save playlist").assertDoesNotExist()
        composeRule.onNodeWithText("Sign in with a member account to save this playlist.").assertIsDisplayed()
    }

    private fun showEmptyPlaylist(width: Dp) =
        showPlaylist(PublicPlaylistState(isLoading = false, playlist = playlist()), width)

    private fun showPlaylist(state: PublicPlaylistState, width: Dp = 400.dp, onToggleSaved: () -> Unit = {}) {
        composeRule.setContent {
            TypeTypeTheme {
                Box(Modifier.requiredWidth(width).requiredHeight(650.dp)) {
                    PublicPlaylistContentGrid(
                        state = state,
                        onNavigateBack = {},
                        onPlayQueue = { _, _, _, _ -> },
                        onOpenChannel = {},
                        onLoadMore = {},
                        onToggleSaved = onToggleSaved,
                        menuScope = emptyMenuScope(),
                    )
                }
            }
        }
    }

    private fun video(id: String, seconds: Long) = Video(
        id = id,
        url = "https://video.example/$id",
        title = "Video $id",
        thumbnailUrl = "",
        uploaderName = "Channel",
        uploaderUrl = "https://channel.example",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = seconds,
        isLive = false,
        viewCount = 0L,
        uploadedAtMillis = 0L,
        isShortFormContent = false,
        shortDescription = null,
    )

    private fun showScreen(state: PublicPlaylistState) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    PublicPlaylistScreen(
                        state = state,
                        onNavigateBack = {},
                        onPlayQueue = { _, _, _, _ -> },
                        onOpenChannel = {},
                        onAction = {},
                    )
                }
            }
        }
    }

    private fun playlist() = SearchPlaylist(
        id = "playlist",
        title = "Playlist",
        url = "https://playlist.example/list",
        thumbnailUrl = "",
        uploaderName = "Channel",
        streamCount = 0L,
        playlistType = "playlist",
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
