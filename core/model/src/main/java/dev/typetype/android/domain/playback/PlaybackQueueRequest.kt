package dev.typetype.android.domain.playback

data class PlaybackQueueRequest(
    val title: String,
    val entries: List<PlaybackQueueEntry>,
    val shuffle: Boolean = false,
    val startUrl: String? = null,
    val more: PlaybackQueuePageSource? = null,
)

// The part of a playlist the queue has not loaded yet. The queue asks for one page at a time, a few videos before its
// end, as the web player does.
fun interface PlaybackQueuePageSource {
    suspend fun next(): Result<PlaybackQueuePage>
}

data class PlaybackQueuePage(
    val entries: List<PlaybackQueueEntry>,
    val more: PlaybackQueuePageSource?,
)

fun PlaybackQueueRequest.toQueueState(): PlaybackQueueState? {
    val distinct = entries.filter { it.videoUrl.isNotBlank() }.distinctBy { it.videoUrl }
    val ordered = if (shuffle) distinct.shuffled() else distinct
    if (ordered.isEmpty()) return null
    return PlaybackQueueState(
        title = title,
        entries = ordered,
        currentIndex = ordered.indexOfFirst { it.videoUrl == startUrl }.coerceAtLeast(0),
    )
}

fun PlaybackQueueState.appendEntries(page: List<PlaybackQueueEntry>, shuffle: Boolean): PlaybackQueueState? {
    if (!isActive) return null
    val known = entries.mapTo(HashSet()) { it.videoUrl }
    val added = page.filter { it.videoUrl.isNotBlank() && known.add(it.videoUrl) }
    if (added.isEmpty()) return null
    return copy(entries = entries + if (shuffle) added.shuffled() else added)
}
