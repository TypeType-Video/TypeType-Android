package dev.typetype.android.feature.search

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.typetype.android.core.ui.components.LocalAnimatedStatePlayback
import dev.typetype.android.core.ui.theme.TypeTypeTheme
import dev.typetype.android.domain.search.SearchFilterOption
import dev.typetype.android.feature.menu.VideoMenuScope
import org.junit.Rule
import org.junit.Test

class SearchScreenStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingSearchHasAnAccessibleState() {
        show(SearchState(query = "kotlin", isLoading = true))

        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun searchFieldExposesItsPurposeWhenEmpty() {
        show(SearchState())

        composeRule.onNodeWithContentDescription("Search YouTube…").assertIsDisplayed()
    }

    @Test
    fun fatalErrorKeepsTheRequestIdReviewable() {
        show(
            SearchState(
                query = "kotlin",
                errorMessage = "Search is unavailable",
                errorRequestId = "request-search",
            ),
        )

        composeRule.onNodeWithText("Search is unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Request request-search").assertIsDisplayed()
    }

    @Test
    fun recentSearchesRemainAvailableBeforeSubmitting() {
        show(SearchState(searchHistory = listOf("Compose accessibility")))

        composeRule.onNodeWithText("Recent searches").assertIsDisplayed()
        composeRule.onNodeWithText("Compose accessibility").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Clear all search history").assertIsDisplayed()
    }

    @Test
    fun aRepeatedRecentSearchIsListedOnce() {
        show(SearchState(searchHistory = listOf("Compose", "compose ", "Compose")))

        composeRule.onAllNodesWithText("Compose").assertCountEquals(1)
    }

    @Test
    fun filtersHaveOneDoorAndNothingIsDrawnWhileNoneNarrows() {
        show(searchState().copy(hasSearched = true, isLoading = true))

        composeRule.onNodeWithContentDescription("Filters").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove Video filter").assertDoesNotExist()
    }

    @Test
    fun aChosenKindOfResultIsCountedAndRemovable() {
        show(searchState().copy(hasSearched = true, isLoading = true, selectedContentFilter = "video"))

        composeRule.onNodeWithContentDescription("Filters (1)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove Video filter").assertIsDisplayed()
    }

    @Test
    fun theFilterSheetHoldsTheKindOfResult() {
        show(searchState())

        composeRule.onNodeWithContentDescription("Filters").performClick()

        composeRule.onNodeWithText("Content type").assertIsDisplayed()
    }

    @Test
    fun twitchHasNoFiltersAndKeepsThoseOfTheOtherServiceAside() {
        show(searchState().copy(twitchAvailable = true, onTwitch = true, selectedContentFilter = "video"))

        composeRule.onNodeWithContentDescription("Search Twitch…").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Filters (1)").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Remove Video filter").assertDoesNotExist()
    }

    @Test
    fun completedSearchHasAnExplicitEmptyState() {
        composeRule.setContent {
            TypeTypeTheme {
                SearchResultsContent(
                    state = SearchState(query = "missing", hasSearched = true),
                    onPlayVideo = {},
                    onOpenChannel = {},
                    onOpenPlaylist = {},
                    onSearchSuggestion = {},
                    onLoadMore = {},
                    menuScope = emptyMenuScope(),
                )
            }
        }

        composeRule.onNodeWithText("No results for \"missing\"").assertIsDisplayed()
    }

    private fun show(state: SearchState) {
        composeRule.setContent {
            CompositionLocalProvider(LocalAnimatedStatePlayback provides false) {
                TypeTypeTheme {
                    SearchScreen(
                        state = state,
                        onNavigateBack = {},
                        onPlayVideo = {},
                        onOpenChannel = {},
                        onOpenPlaylist = {},
                        onAction = {},
                    )
                }
            }
        }
    }

    private fun emptyMenuScope() = VideoMenuScope(
        watchedUrls = emptySet(),
        blockedVideoUrls = emptySet(),
        blockedChannelUrls = emptySet(),
        blockedKeywords = emptySet(),
        liked = emptySet(),
        watchLater = emptySet(),
        onAction = { _, _ -> },
    )

    private fun searchState() = SearchState(
        query = "kotlin",
        contentFilters = listOf(
            SearchFilterOption(value = "video", label = "video", isDefault = false),
        ),
    )
}
