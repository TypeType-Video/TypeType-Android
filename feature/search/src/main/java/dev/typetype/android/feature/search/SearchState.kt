package dev.typetype.android.feature.search

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.search.SearchChannel
import dev.typetype.android.domain.search.SearchFilterOption
import dev.typetype.android.domain.search.SearchFilterGroup
import dev.typetype.android.domain.search.SearchPage
import dev.typetype.android.domain.search.SearchPlaylist
import dev.typetype.android.domain.services.PluginService

data class SearchState(
    val query: String = "",
    val service: Int = 0,
    val pluginServices: List<PluginService> = emptyList(),
    val twitchAvailable: Boolean = false,
    val onTwitch: Boolean = false,
    val isLoading: Boolean = false,
    val results: List<Video> = emptyList(),
    val channels: List<SearchChannel> = emptyList(),
    val playlists: List<SearchPlaylist> = emptyList(),
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
    val hasSearched: Boolean = false,
    val searchHistory: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val contentFilters: List<SearchFilterOption> = emptyList(),
    val filterGroups: List<SearchFilterGroup> = emptyList(),
    val selectedContentFilter: String? = null,
    val selectedFilters: List<String> = emptyList(),
    val searchSuggestion: String? = null,
    val isCorrectedSearch: Boolean = false,
    val nextPage: String? = null,
    val isLoadingMore: Boolean = false,
    val loadMoreError: Boolean = false,
)

internal fun SearchState.searching(query: String): SearchState = copy(
    query = query,
    isLoading = true,
    errorMessage = null,
    errorRequestId = null,
    suggestions = emptyList(),
    results = emptyList(),
    channels = emptyList(),
    playlists = emptyList(),
    nextPage = null,
    loadMoreError = false,
)

/** Twitch keeps its own results: here a search on it is only its words. */
internal fun SearchState.searchedOnTwitch(query: String): SearchState =
    searching(query).copy(isLoading = false, hasSearched = true, searchSuggestion = null)

internal fun SearchState.withPage(page: SearchPage): SearchState = copy(
    isLoading = false,
    results = page.videos,
    channels = page.channels.distinctBy { it.url },
    playlists = page.playlists.distinctBy { it.url },
    searchSuggestion = page.suggestion,
    isCorrectedSearch = page.isCorrected,
    nextPage = page.nextSearchCursor(),
    hasSearched = true,
)

internal fun SearchState.withNextPage(page: SearchPage, cursor: String): SearchState = copy(
    results = (results + page.videos).distinctBy { it.url },
    channels = (channels + page.channels).distinctBy { it.url },
    playlists = (playlists + page.playlists).distinctBy { it.url },
    nextPage = page.nextSearchCursor(cursor),
    isLoadingMore = false,
)

internal fun SearchState.withoutSearch(): SearchState = copy(
    query = "",
    results = emptyList(),
    channels = emptyList(),
    playlists = emptyList(),
    suggestions = emptyList(),
    hasSearched = false,
    errorMessage = null,
    errorRequestId = null,
    searchSuggestion = null,
    isCorrectedSearch = false,
    nextPage = null,
    loadMoreError = false,
)
