package dev.typetype.android.feature.player

import dev.typetype.android.domain.library.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal class PlayerLibraryStatusObserver(
    private val repository: LibraryRepository,
    private val observeIsDisliked: (String) -> Flow<Boolean>,
    private val scope: CoroutineScope,
    private val currentUrl: () -> String?,
    private val onLikedChanged: (Boolean) -> Unit,
    private val onDislikedChanged: (Boolean) -> Unit,
    private val onWatchLaterChanged: (Boolean) -> Unit,
) {
    private var likedJob: Job? = null
    private var dislikedJob: Job? = null
    private var watchLaterJob: Job? = null

    fun observe(url: String) {
        clear()
        likedJob = scope.launch {
            repository.observeIsFavorite(url).distinctUntilChanged().collect { isLiked ->
                if (currentUrl() == url) onLikedChanged(isLiked)
            }
        }
        dislikedJob = scope.launch {
            observeIsDisliked(url).collect { isDisliked ->
                if (currentUrl() == url) onDislikedChanged(isDisliked)
            }
        }
        watchLaterJob = scope.launch {
            repository.observeIsInWatchLater(url).distinctUntilChanged().collect { inWatchLater ->
                if (currentUrl() == url) onWatchLaterChanged(inWatchLater)
            }
        }
    }

    fun clear() {
        likedJob?.cancel()
        dislikedJob?.cancel()
        watchLaterJob?.cancel()
        likedJob = null
        dislikedJob = null
        watchLaterJob = null
    }
}
