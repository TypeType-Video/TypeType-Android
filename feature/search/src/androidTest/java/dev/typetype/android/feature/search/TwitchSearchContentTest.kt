package dev.typetype.android.feature.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.twitch.TwitchCategory
import dev.typetype.android.domain.twitch.TwitchChannel
import dev.typetype.android.feature.menu.VideoMenuScope
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TwitchSearchContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()

    @Test
    fun aFoundChannelOpensItsPageAndABlockedOneIsLeftOut() {
        val page = TwitchSearchPage(channels = listOf(channel("space"), channel("moon")))
        show(TwitchSearchState("spa").with(TwitchSearchKind.Channels, page), blocked = setOf("https://www.twitch.tv/moon"))

        composeRule.onNodeWithText("moon").assertDoesNotExist()
        composeRule.onNodeWithText("space").performClick()

        assertEquals(listOf("https://www.twitch.tv/space"), opened)
    }

    @Test
    fun aFoundCategoryOpensAndTheTabsAreAlwaysThere() {
        val page = TwitchSearchPage(categories = listOf(TwitchCategory("1", "Chess", "chess", null, 1_200)))
        show(TwitchSearchState("che", TwitchSearchKind.Categories).with(TwitchSearchKind.Categories, page))

        composeRule.onNodeWithText("Chess").performClick()
        composeRule.onNodeWithText("Lives").performClick()

        assertEquals(listOf("chess", "Lives"), opened)
    }

    @Test
    fun nothingFoundSaysSo() {
        show(TwitchSearchState("zzz").with(TwitchSearchKind.Channels, TwitchSearchPage()))

        composeRule.onNodeWithText("No results for \"zzz\"").assertIsDisplayed()
    }

    private fun show(state: TwitchSearchState, blocked: Set<String> = emptySet()) = composeRule.setContent {
        TypeTypeTheme {
            TwitchSearchContent(
                state = state,
                menuScope = VideoMenuScope(
                    watchedUrls = emptySet(),
                    blockedVideoUrls = emptySet(),
                    blockedChannelUrls = blocked,
                    blockedKeywords = emptySet(),
                    liked = emptySet(),
                    watchLater = emptySet(),
                    onAction = { _, _ -> },
                ),
                onSelect = { opened += it.name },
                onPlayVideo = {},
                onOpenChannel = { opened += it },
                onOpenCategory = { opened += it.slug },
                onRetry = {},
                onLoadMore = {},
            )
        }
    }

    private fun channel(login: String) = TwitchChannel(login, login, null, "", null, 12, live = null)
}
