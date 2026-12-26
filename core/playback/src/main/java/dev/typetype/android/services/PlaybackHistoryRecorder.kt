package dev.typetype.android.services

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import dev.typetype.android.domain.library.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class PlaybackHistoryRecorder(
    private val player: Player,
    private val repository: LibraryRepository,
) : Player.Listener, AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastRecordedVideoUrl: String? = null
    private var waiting: Job? = null

    init {
        player.addListener(this)
        player.currentMediaItem?.let(::record)
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (mediaItem == null) {
            lastRecordedVideoUrl = null
            return
        }
        record(mediaItem)
    }

    /** A Short swiped away at once was not watched: it stays out of the history. */
    private suspend fun awaitWatched(item: PlaybackHistoryItem) {
        val enough = minOf(WATCHED_MILLIS, item.durationSeconds * 500L)
        while (player.currentPosition < enough) delay(CHECK_MILLIS)
    }

    override fun close() {
        player.removeListener(this)
        scope.cancel()
    }

    private fun record(mediaItem: MediaItem) {
        val item = mediaItem.historyItem() ?: return
        if (lastRecordedVideoUrl == item.videoUrl) return
        lastRecordedVideoUrl = item.videoUrl
        waiting?.cancel()
        if (item.durationSeconds !in 1L..SHORT_SECONDS) return add(item)
        waiting = scope.launch {
            awaitWatched(item)
            add(item)
        }
    }

    private fun add(item: PlaybackHistoryItem) {
        scope.launch {
            repository.addHistory(
                videoUrl = item.videoUrl,
                title = item.title,
                thumbnail = item.thumbnailUrl,
                duration = item.durationSeconds,
                channelName = item.channelName,
                channelUrl = item.channelUrl,
                channelAvatarUrl = item.channelAvatarUrl,
            )
        }
    }
}

private const val SHORT_SECONDS = 180L
private const val WATCHED_MILLIS = 3_000L
private const val CHECK_MILLIS = 500L

private data class PlaybackHistoryItem(
    val videoUrl: String,
    val title: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String,
)

private fun MediaItem.historyItem(): PlaybackHistoryItem? {
    val videoUrl = mediaId.takeIf(String::isNotBlank) ?: return null
    val extras = requestMetadata.extras ?: Bundle.EMPTY
    return PlaybackHistoryItem(
        videoUrl = videoUrl,
        title = extras.getString(MergedStreamMediaKeys.EXTRA_VIDEO_TITLE)
            ?: mediaMetadata.title?.toString().orEmpty(),
        thumbnailUrl = extras.getString(MergedStreamMediaKeys.EXTRA_VIDEO_THUMBNAIL)
            ?: mediaMetadata.artworkUri?.toString().orEmpty(),
        durationSeconds = extras.getLong(MergedStreamMediaKeys.EXTRA_VIDEO_DURATION_SECONDS),
        channelName = extras.getString(MergedStreamMediaKeys.EXTRA_CHANNEL_NAME)
            ?: mediaMetadata.artist?.toString().orEmpty(),
        channelUrl = extras.getString(MergedStreamMediaKeys.EXTRA_CHANNEL_URL).orEmpty(),
        channelAvatarUrl = extras.getString(MergedStreamMediaKeys.EXTRA_CHANNEL_AVATAR).orEmpty(),
    )
}
