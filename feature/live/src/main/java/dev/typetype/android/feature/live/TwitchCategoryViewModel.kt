package dev.typetype.android.feature.live

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.core.ui.navigation.TwitchCategoryRoute
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.twitch.TwitchLanguageSettings
import dev.typetype.android.domain.twitch.TwitchRepository
import dev.typetype.android.domain.twitch.toggleTwitchLanguage
import dev.typetype.android.domain.twitch.twitchLanguageQuery
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TwitchCategoryState(
    val name: String,
    val languages: List<String> = emptyList(),
    val videos: List<Video> = emptyList(),
    val cursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val loadMoreError: Boolean = false,
    val errorMessage: String? = null,
    val errorRequestId: String? = null,
)

@HiltViewModel
class TwitchCategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val twitch: TwitchRepository,
    private val languageSettings: TwitchLanguageSettings,
    private val errorMapper: UserErrorMapper,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<TwitchCategoryRoute>()
    private val words = route.slug.replace('-', ' ')
    private val _state = MutableStateFlow(TwitchCategoryState(route.name ?: words.replaceFirstChar(Char::uppercase)))
    val state = _state.asStateFlow()
    private var job: Job? = null

    init {
        if (route.name == null) findName()
        viewModelScope.launch {
            languageSettings.languages.collect { languages ->
                _state.update { it.copy(languages = languages) }
                refresh()
            }
        }
    }

    // A link names the category by its slug only.
    private fun findName() {
        viewModelScope.launch {
            val category = twitch.searchCategories(words).getOrNull()?.items?.firstOrNull { it.slug == route.slug } ?: return@launch
            _state.update { it.copy(name = category.name) }
        }
    }

    fun refresh() {
        job?.cancel()
        _state.update { TwitchCategoryState(it.name, it.languages) }
        job = viewModelScope.launch {
            lives(null).fold(
                onSuccess = { page ->
                    _state.update { it.copy(videos = page.items.distinctBy(Video::url), cursor = page.cursor, isLoading = false) }
                },
                onFailure = { failure ->
                    val details = errorMapper.details(failure, R.string.live_load_failed)
                    _state.update { it.copy(isLoading = false, errorMessage = details.message, errorRequestId = details.requestId) }
                },
            )
        }
    }

    fun loadMore() {
        val current = _state.value
        val cursor = current.cursor ?: return
        if (current.isLoading || current.isLoadingMore) return
        _state.update { it.copy(isLoadingMore = true, loadMoreError = false) }
        job = viewModelScope.launch {
            lives(cursor).fold(
                onSuccess = { page ->
                    _state.update {
                        it.copy(
                            videos = (it.videos + page.items).distinctBy(Video::url),
                            cursor = page.cursor,
                            isLoadingMore = false,
                        )
                    }
                },
                onFailure = { _state.update { it.copy(isLoadingMore = false, loadMoreError = true) } },
            )
        }
    }

    fun toggleLanguage(code: String) {
        viewModelScope.launch { languageSettings.setLanguages(toggleTwitchLanguage(_state.value.languages, code)) }
    }

    fun clearLanguages() {
        viewModelScope.launch { languageSettings.setLanguages(emptyList()) }
    }

    private suspend fun lives(cursor: String?) =
        twitch.categoryLives(route.slug, cursor, twitchLanguageQuery(_state.value.languages))
}
