package dev.typetype.android.feature.live

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.domain.twitch.TwitchChannel
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LiveContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun livesAreListedUnderTheirHeaderAndOpenTheirChannelLive() {
        val opened = AtomicReference<String>()
        show(LiveState(videos = listOf(video())), onPlayVideo = opened::set)

        composeRule.onNodeWithText("Live now on Twitch").assertIsDisplayed()
        composeRule.onNodeWithText("Building a castle").performClick()

        assertEquals("https://www.twitch.tv/space", opened.get())
    }

    @Test
    fun aFailedFirstPageOffersARetry() {
        var retried = false
        show(LiveState(errorMessage = "Twitch lives could not be loaded"), onRetry = { retried = true })

        composeRule.onNodeWithText("Twitch lives could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(true, retried)
    }

    @Test
    fun aCategoryIsChosenInTheFiltersAndAFoundChannelOpensItsPage() {
        val category = AtomicReference<String>()
        val channel = AtomicReference<String>()
        val state = LiveState(
            videos = listOf(video()),
            categories = listOf(justChatting()),
            query = "spa",
            channels = listOf(TwitchChannel("space", "Space", null, "", null, 0, live = video())),
        )
        show(state, onOpenChannel = channel::set, onSelectCategory = category::set)

        composeRule.onNodeWithText("Live now").assertIsDisplayed()
        composeRule.onAllNodesWithText("Space").onFirst().performClick()
        composeRule.onNodeWithContentDescription("Filters").performClick()
        composeRule.onNodeWithText("Just Chatting").performClick()

        assertEquals("just-chatting", category.get())
        assertEquals("https://www.twitch.tv/space", channel.get())
    }

    @Test
    fun theChannelSearchWaitsBehindItsButton() {
        show(LiveState(videos = listOf(video())))

        composeRule.onNodeWithText("Search Twitch channels").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Search Twitch channels").performClick()
        composeRule.onNodeWithText("Search Twitch channels").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close search").assertIsDisplayed()
    }

    @Test
    fun whatNarrowsTheListIsShownAndRemovedWhereItIsRead() {
        val category = AtomicReference<String?>("unset")
        val state = LiveState(videos = listOf(video()), categories = listOf(justChatting()), category = "just-chatting")
        show(state, onSelectCategory = category::set)

        composeRule.onNodeWithContentDescription("Filters (1)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove Just Chatting filter").performClick()

        assertEquals(null, category.get())
    }

    @Test
    fun aFollowedLiveLeadsThePageAndIsNotRepeatedBelow() {
        show(LiveState(followed = listOf(TwitchChannel("space", "Space", null, "", null, 0, live = video())), videos = listOf(video(), video("moon", "Landing on the moon"))))

        composeRule.onAllNodesWithText("Building a castle").assertCountEquals(1)
        val followed = composeRule.onNodeWithText("Building a castle").fetchSemanticsNode().boundsInRoot
        val header = composeRule.onNodeWithText("Live now on Twitch").fetchSemanticsNode().boundsInRoot
        assertTrue(followed.bottom < header.top)
    }

    @Test
    fun aBroadcastLeftUnfinishedIsOfferedOnceWithWhatRemains() {
        val opened = AtomicReference<String>()
        val url = "https://www.twitch.tv/videos/1"
        val begun = HistoryItem(
            id = "1", url = url, title = "Castle, day one", thumbnailUrl = "", channelName = "Space",
            durationSeconds = 7_200, progressSeconds = 3_600, watchedAtMillis = 1,
        )
        show(LiveState(unfinished = listOf(begun), replays = listOf(video().copy(url = url, title = "Castle, day one", isLive = false))), onPlayVideo = opened::set)

        composeRule.onNodeWithText("To finish").assertIsDisplayed()
        composeRule.onNodeWithText("Space · 1 h 00 left").assertIsDisplayed()
        composeRule.onAllNodesWithText("Castle, day one").assertCountEquals(1)
        composeRule.onNodeWithText("Castle, day one").performClick()

        assertEquals(url, opened.get())
    }

    @Test
    fun noLiveSaysSoAndOffersToDropTheFilters() {
        var cleared = false
        show(LiveState(languages = listOf("FR")), onClearLanguages = { cleared = true })

        composeRule.onNodeWithText("No live right now").assertIsDisplayed()
        composeRule.onNodeWithText("Reset").performClick()

        assertTrue(cleared)
    }

    private fun show(
        state: LiveState,
        onPlayVideo: (String) -> Unit = {},
        onRetry: () -> Unit = {},
        onOpenChannel: (String) -> Unit = {},
        onSelectCategory: (String?) -> Unit = {},
        onClearLanguages: () -> Unit = {},
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    LiveContent(
                        state = state,
                        onPlayVideo = onPlayVideo,
                        onRetry = onRetry,
                        onOpenChannel = onOpenChannel,
                        onLoadMore = {},
                        onSelectCategory = onSelectCategory,
                        onClearLanguages = onClearLanguages,
                    )
                }
            }
        }
    }

    private fun justChatting() =
        TwitchCategory(id = "509658", name = "Just Chatting", slug = "just-chatting", boxArtUrl = null, viewers = null)

    private fun video(login: String = "space", title: String = "Building a castle") = Video(
        id = "https://www.twitch.tv/$login",
        url = "https://www.twitch.tv/$login",
        title = title,
        thumbnailUrl = "",
        uploaderName = "Space",
        uploaderUrl = "https://www.twitch.tv/$login",
        uploaderAvatarUrl = "",
        uploaderVerified = false,
        durationSeconds = 0L,
        isLive = true,
        viewCount = 1_084L,
        uploadedAtMillis = 1L,
        isShortFormContent = false,
        shortDescription = null,
        isLiveContent = true,
    )
}
