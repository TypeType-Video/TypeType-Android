package dev.typetype.android.feature.shorts

import dev.typetype.android.domain.feed.ShortsNext
import dev.typetype.android.domain.feed.ShortsRequest
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.feed.shortIdentity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Brings the Shorts that come next. A server that has just started, or that YouTube slows down, answers with a few
 * Shorts or with none: it is asked again, soon at first and then less often, for as long as someone stands at the end.
 */
internal class ShortsSupply(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<ShortsState>,
    private val visit: ShortsVisit,
    private val next: suspend (ShortsRequest) -> Result<ShortsNext>,
    private val onAdded: (List<Video>) -> Unit,
    private val onFailure: (Throwable) -> Unit,
) {
    private var job: Job? = null
    private var dry = false

    val active: Boolean get() = job?.isActive == true

    fun stop() {
        job?.cancel()
        dry = false
    }

    fun start() {
        stop()
        ask()
    }

    fun more() {
        val current = state.value
        if (current.isLoading || !current.hasMore || active) return
        state.update { it.copy(isLoadingMore = true, loadMoreError = false) }
        ask()
    }

    private fun ask() {
        job = scope.launch {
            if (dry) delay(DRY_MILLIS)
            repeat(TRIES) {
                when (page()) {
                    Answer.Added, Answer.Ended -> {
                        dry = false
                        return@launch
                    }
                    Answer.Failed -> return@launch
                    Answer.Nothing -> delay(PREPARING_MILLIS)
                    Answer.Onward -> Unit
                }
            }
            dry = true
            state.update { it.copy(isLoading = false, isLoadingMore = false) }
        }
    }

    private suspend fun page(): Answer {
        val request = visit.request(state.value.videos)
        val next = next(request).getOrElse { failure ->
            onFailure(failure)
            return Answer.Failed
        }
        visit.answered(request, next)
        val known = state.value.videos.mapTo(mutableSetOf()) { it.shortIdentity() }
        val additions = next.videos.filter { known.add(it.shortIdentity()) }
        val answer = when {
            additions.isNotEmpty() -> Answer.Added
            next.continuation != null -> Answer.Onward
            next.hasMore || next.preparing -> Answer.Nothing
            else -> Answer.Ended
        }
        val over = answer == Answer.Added || answer == Answer.Ended
        state.update {
            it.copy(
                videos = it.videos + additions,
                hasMore = answer != Answer.Ended && (next.hasMore || next.preparing),
                isLoading = it.isLoading && !over,
                isLoadingMore = it.isLoadingMore && !over,
            )
        }
        if (additions.isNotEmpty()) onAdded(additions)
        return answer
    }

    /** Onward is a page of an older server that holds nothing new and leads to the next; Ended, its last one. */
    private enum class Answer { Added, Nothing, Onward, Ended, Failed }

    companion object {
        const val TRIES = 6
        const val PREPARING_MILLIS = 2_000L
        const val DRY_MILLIS = 15_000L
    }
}
