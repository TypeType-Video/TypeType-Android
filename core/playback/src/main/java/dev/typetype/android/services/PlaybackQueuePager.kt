package dev.typetype.android.services

import dev.typetype.android.domain.playback.PlaybackQueuePageSource
import dev.typetype.android.domain.playback.PlaybackQueueState
import dev.typetype.android.domain.playback.appendEntries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val PREFETCH_REMAINING_ITEMS = 10

internal class PlaybackQueuePager(
    private val scope: CoroutineScope,
    state: StateFlow<PlaybackQueueState>,
    private val edit: ((PlaybackQueueState) -> PlaybackQueueState?) -> Unit,
) {
    private var source: PlaybackQueuePageSource? = null
    private var shuffle = false
    private var job: Job? = null

    init {
        scope.launch { state.collect(::onQueue) }
    }

    fun reset(source: PlaybackQueuePageSource?, shuffle: Boolean) {
        job?.cancel()
        job = null
        this.source = source
        this.shuffle = shuffle
    }

    private fun onQueue(queue: PlaybackQueueState) {
        val pending = source ?: return
        if (!queue.isActive) return reset(null, shuffle = false)
        if (job?.isActive == true) return
        if (queue.entries.lastIndex - queue.currentIndex >= PREFETCH_REMAINING_ITEMS) return
        job = scope.launch {
            pending.next().onSuccess { page ->
                if (source !== pending) return@onSuccess
                source = page.more
                edit { it.appendEntries(page.entries, shuffle) }
            }
        }
    }
}
