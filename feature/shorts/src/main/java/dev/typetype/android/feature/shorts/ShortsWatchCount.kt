package dev.typetype.android.feature.shorts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.media3.common.C
import androidx.media3.common.Player
import dev.typetype.android.domain.feed.ShortPlayed
import dev.typetype.android.domain.feed.Video
import kotlinx.coroutines.delay

/** Counts what really played: a jump of the bar adds nothing, a loop goes on counting. */
internal class ShortsWatchCount {
    private var watchedMillis = 0L
    private var durationMillis = 0L
    private var last: Long? = null

    fun at(positionMillis: Long, durationMillis: Long) {
        if (durationMillis > 0L) this.durationMillis = durationMillis
        val step = positionMillis - (last ?: positionMillis)
        if (step in 1L until JUMP_MILLIS) watchedMillis += step
        if (watchedMillis == 0L) watchedMillis = SEEN_MILLIS
        last = positionMillis
    }

    fun played(video: Video): ShortPlayed? = if (watchedMillis == 0L) null else ShortPlayed(
        url = video.url,
        title = video.title,
        channelUrl = video.uploaderUrl,
        durationSeconds = if (durationMillis > 0L) durationMillis / 1_000.0 else video.durationSeconds.coerceAtLeast(0L).toDouble(),
        watchedSeconds = watchedMillis / 1_000.0,
    )

    private companion object {
        const val JUMP_MILLIS = 2_000L
        const val SEEN_MILLIS = 200L
    }
}

/** Tells what was watched of [video] once it leaves the screen. */
@Composable
internal fun ShortsWatchEffect(player: Player?, video: Video?, onLeft: (ShortPlayed) -> Unit) {
    val tell by rememberUpdatedState(onLeft)
    LaunchedEffect(player, video?.url) {
        if (player == null || video == null) return@LaunchedEffect
        val count = ShortsWatchCount()
        try {
            while (true) {
                if (player.isPlaying && player.currentMediaItem?.mediaId == video.url) {
                    count.at(player.currentPosition, player.duration.takeIf { it != C.TIME_UNSET } ?: 0L)
                }
                delay(WATCH_STEP_MILLIS)
            }
        } finally {
            count.played(video)?.let(tell)
        }
    }
}

private const val WATCH_STEP_MILLIS = 250L
