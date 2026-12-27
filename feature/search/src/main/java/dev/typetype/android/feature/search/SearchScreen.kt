package dev.typetype.android.feature.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.VideoGridSkeleton
import dev.typetype.android.domain.navigation.LinkTarget
import dev.typetype.android.domain.twitch.TwitchCategory

@Composable
fun SearchRoute(
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit = {},
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    onOpenCategory: (TwitchCategory) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.links.collect { target ->
            when (target) {
                is LinkTarget.Video -> onPlayVideo(target.url)
                is LinkTarget.Channel -> onOpenChannel(target.url)
                is LinkTarget.Playlist -> onOpenPlaylist(target.url)
                is LinkTarget.ShortLink -> Unit
            }
        }
    }
    SearchScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onOpenPlaylist = onOpenPlaylist,
        onOpenCategory = onOpenCategory,
        onAction = viewModel::onAction,
    )
}

@Composable
fun SearchScreen(
    state: SearchState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onOpenPlaylist: (playlistUrl: String) -> Unit,
    onOpenCategory: (TwitchCategory) -> Unit = {},
    onAction: (SearchAction) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    // Coming back from a video lands on the results: the keyboard must not rise over them.
    LaunchedEffect(Unit) { if (!state.hasSearched) focusRequester.requestFocus() }
    fun leaveField() {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun submitTerm(term: String) {
        leaveField()
        onAction(SearchAction.OnSuggestionClick(term))
    }

    fun clearFilters() {
        if (state.selectedContentFilter != null) onAction(SearchAction.OnContentFilterSelect(null))
        else onAction(SearchAction.OnResetFilters)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        SearchField(
            query = state.query,
            serviceName = searchServiceName(state),
            activeFilters = state.activeFilterCount(),
            hasFilters = state.hasFilters(),
            onQueryChange = { onAction(SearchAction.OnQueryChange(it)) },
            onSubmit = {
                leaveField()
                onAction(SearchAction.OnSearch)
            },
            onClear = {
                onAction(SearchAction.OnClearQuery)
                focusRequester.requestFocus()
            },
            onNavigateBack = onNavigateBack,
            onOpenFilters = {
                leaveField()
                filtersOpen = true
            },
            focusRequester = focusRequester,
        )
        SearchServiceSelector(
            state = state,
            onServiceSelect = { onAction(SearchAction.OnServiceSelect(it)) },
            onTwitchSelect = { onAction(SearchAction.OnTwitchSelect) },
        )
        if (state.hasSearched) {
            ActiveSearchFilters(
                state = state,
                onContentSelect = { onAction(SearchAction.OnContentFilterSelect(it)) },
                onFilterToggle = { groupKey, value -> onAction(SearchAction.OnFilterToggle(groupKey, value)) },
            )
        }

        when {
            state.isLoading -> VideoGridSkeleton(verticalPadding = 12.dp)
            state.errorMessage != null -> AnimatedError(
                message = state.errorMessage,
                requestId = state.errorRequestId,
                onRetry = { onAction(SearchAction.OnSearch) },
            )
            !state.hasSearched -> SuggestionsAndHistory(
                query = state.query,
                suggestions = state.suggestions,
                history = state.searchHistory,
                onSuggestionClick = ::submitTerm,
                onSuggestionFill = { onAction(SearchAction.OnQueryChange(it)) },
                onHistoryClick = ::submitTerm,
                onClearHistory = { onAction(SearchAction.OnClearHistory) },
            )
            state.onTwitch -> TwitchSearchResults(state.query, onPlayVideo, onOpenChannel, onOpenCategory)
            else -> SearchResultsGrid(
                state = state,
                onPlayVideo = onPlayVideo,
                onOpenChannel = onOpenChannel,
                onOpenPlaylist = onOpenPlaylist,
                onSearchSuggestion = { onAction(SearchAction.OnSuggestionClick(it)) },
                onLoadMore = { onAction(SearchAction.OnLoadMore) },
                onClearFilters = ::clearFilters,
            )
        }
    }

    if (filtersOpen) {
        SearchFiltersSheet(
            state = state,
            onContentSelect = { onAction(SearchAction.OnContentFilterSelect(it)) },
            onFilterToggle = { groupKey, value -> onAction(SearchAction.OnFilterToggle(groupKey, value)) },
            onReset = ::clearFilters,
            onDismiss = { filtersOpen = false },
        )
    }
}
