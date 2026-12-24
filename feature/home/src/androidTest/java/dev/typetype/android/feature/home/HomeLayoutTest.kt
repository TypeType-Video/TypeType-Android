package dev.typetype.android.feature.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.feed.HomeRecommendationRow
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.preferences.HomeLayout
import dev.typetype.android.feature.menu.VideoMenuScope
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rowsShowTheirCategoryTitles() {
        show(HomeLayout.Rows)

        composeRule.onNodeWithText("Space row").assertIsDisplayed()
        composeRule.onNodeWithText("First video").assertIsDisplayed()
    }

    @Test
    fun gridShowsTheVideosWithoutCategoryTitles() {
        show(HomeLayout.Grid)

        composeRule.onNodeWithText("Space row").assertDoesNotExist()
        composeRule.onNodeWithText("First video").assertIsDisplayed()
    }

    @Test
    fun theLayoutButtonGivesTheOtherLayout() {
        val chosen = AtomicReference<HomeLayout>()
        composeRule.setContent { TypeTypeTheme { HomeLayoutButton(HomeLayout.Rows, chosen::set) } }

        composeRule.onNodeWithContentDescription("Home layout: switch to “As usual”").performClick()

        assertEquals(HomeLayout.Grid, chosen.get())
    }

    @Test
    fun begunVideosWaitInTheResumeStripNotOnAShelf() {
        show(HomeLayout.Rows)

        composeRule.onNodeWithText("Finish these").assertDoesNotExist()
        composeRule.onNodeWithText("Half watched").assertIsDisplayed()
    }

    @Test
    fun hidingContinueWatchingAlsoHidesTheRecommendedRow() {
        show(HomeLayout.Rows, hideContinue = true)

        composeRule.onNodeWithText("Space row").assertIsDisplayed()
        composeRule.onNodeWithText("Finish these").assertDoesNotExist()
        composeRule.onNodeWithText("Half watched").assertDoesNotExist()
    }

    @Test
    fun hidingContinueWatchingAlsoTakesItsVideosOutOfTheGrid() {
        show(HomeLayout.Grid, hideContinue = true)

        composeRule.onNodeWithText("First video").assertIsDisplayed()
        composeRule.onNodeWithText("Half watched").assertDoesNotExist()
    }

    @Test
    fun videosWithoutAnIdentifierAreAllShown() {
        val replays = listOf("First replay", "Second replay").map { video(it, it).copy(id = "") }
        show(HomeState(videos = replays, feedKind = HomeFeedKind.Trending))

        composeRule.onNodeWithText("First replay").assertIsDisplayed()
        composeRule.onNodeWithText("Second replay").assertExists()
    }

    private fun show(layout: HomeLayout, hideContinue: Boolean = false, onAction: (HomeAction) -> Unit = {}) = show(
        HomeState(
            videos = listOf(video("first", "First video"), video("half", "Half watched")),
            layout = layout,
            hideContinueWatching = hideContinue,
            recommender = HomeRecommenderState(
                algorithm = "typetype",
                rows = listOf(
                    HomeRecommendationRow(
                        id = "space",
                        title = "Space row",
                        reason = "topic",
                        reasonRef = null,
                        videoUrls = listOf("https://video.example/first"),
                    ),
                    HomeRecommendationRow(
                        id = "again",
                        title = "Finish these",
                        reason = "continue",
                        reasonRef = null,
                        videoUrls = listOf("https://video.example/half"),
                    ),
                ),
            ),
        ),
        onAction,
    )

    private fun show(state: HomeState, onAction: (HomeAction) -> Unit = {}) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    HomeContent(
                        state = state,
                        menuScope = VideoMenuScope(
                            watchedUrls = emptySet(),
                            blockedVideoUrls = emptySet(),
                            blockedChannelUrls = emptySet(),
                            blockedKeywords = emptySet(),
                            liked = emptySet(),
                            watchLater = emptySet(),
                            onAction = { _, _ -> },
                        ),
                        onPlayVideo = {},
                        onOpenChannel = {},
                        onRetry = {},
                        onLoadMore = {},
                        onAction = onAction,
                    )
                }
            }
        }
    }

    private fun video(id: String, title: String) = Video(
        id = id,
        url = "https://video.example/$id",
        title = title,
        thumbnailUrl = "",
        uploaderName = "Channel",
        uploaderUrl = "https://channel.example/channel",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 180L,
        isLive = false,
        viewCount = 1L,
        uploadedAtMillis = 1L,
        isShortFormContent = false,
        shortDescription = null,
    )
}
