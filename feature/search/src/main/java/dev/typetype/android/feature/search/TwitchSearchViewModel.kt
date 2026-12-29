package dev.typetype.android.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.domain.twitch.TwitchRepository
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Searches Twitch one kind at a time: a tab asks the server only once it is opened. */
@HiltViewModel
class TwitchSearchViewModel @Inject constructor(
    private val twitch: TwitchRepository,
    private val errorMapper: UserErrorMapper,
) : ViewModel() {
    private val _state = MutableStateFlow(TwitchSearchState())
    val state = _state.asStateFlow()
    private val jobs = mutableMapOf<TwitchSearchKind, Job>()

    fun search(query: String) {
        val text = query.trim()
        if (text.isEmpty() || text == _state.value.query) return
        jobs.values.forEach(Job::cancel)
        _state.update { TwitchSearchState(text, it.kind) }
        load(_state.value.kind)
    }

    fun select(kind: TwitchSearchKind) {
        _state.update { it.copy(kind = kind) }
        if (kind !in _state.value.pages) load(kind)
    }

    fun retry() = load(_state.value.kind)

    private fun load(kind: TwitchSearchKind) {
        jobs[kind]?.cancel()
        _state.update { it.with(kind, TwitchSearchPage(isLoading = true)) }
        jobs[kind] = viewModelScope.launch {
            fetch(kind, _state.value.query, null).fold(
                onSuccess = { page -> _state.update { it.with(kind, TwitchSearchPage().followedBy(page)) } },
                onFailure = { failure ->
                    val details = errorMapper.details(failure, R.string.search_failed)
                    _state.update {
                        it.with(kind, TwitchSearchPage(errorMessage = details.message, errorRequestId = details.requestId))
                    }
                },
            )
        }
    }

    fun loadMore() {
        val current = _state.value
        val kind = current.kind
        val page = current.page
        val cursor = page.cursor ?: return
        if (page.isLoading || page.isLoadingMore) return
        _state.update { it.with(kind, page.copy(isLoadingMore = true, loadMoreError = false)) }
        jobs[kind] = viewModelScope.launch {
            fetch(kind, current.query, cursor).fold(
                onSuccess = { next -> _state.update { it.with(kind, page.followedBy(next)) } },
                onFailure = { _state.update { it.with(kind, page.copy(loadMoreError = true)) } },
            )
        }
    }

    private suspend fun fetch(kind: TwitchSearchKind, query: String, cursor: String?): Result<TwitchSearchPage> = when (kind) {
        TwitchSearchKind.Channels -> twitch.searchChannels(query, cursor).map { TwitchSearchPage(channels = it.items, cursor = it.cursor) }
        TwitchSearchKind.Lives -> twitch.searchLives(query, cursor).map { TwitchSearchPage(lives = it.items, cursor = it.cursor) }
        // Twitch has a dozen games called "Chess" and lists the watched one ninth.
        TwitchSearchKind.Categories -> twitch.searchCategories(query, cursor).map { page ->
            TwitchSearchPage(categories = page.items.sortedByDescending { it.viewers ?: 0 }, cursor = page.cursor)
        }
    }
}
