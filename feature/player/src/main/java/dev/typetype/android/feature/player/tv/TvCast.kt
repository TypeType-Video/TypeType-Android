package dev.typetype.android.feature.player.tv

import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvScreen

enum class TvCastEnd { Stopped, Gone, Unreachable }

/** A video of this phone that plays on a TV. */
data class TvCast(
    val videoUrl: String,
    val tv: RemoteTv,
    val startedAt: Long,
    /** What the TV played before, to tell the video it was just sent from the one it is leaving. */
    val before: String?,
    /** What the TV plays for this phone, once it does. */
    val showing: String? = null,
    val positionMs: Long,
    val heardAt: Long = startedAt,
    val ended: TvCastEnd? = null,
) {
    val opening: Boolean get() = showing == null && ended == null
    val playing: Boolean get() = showing != null && ended == null

    fun after(state: RemoteTv, now: Long): TvCast {
        val url = state.video?.url
        return when {
            ended != null -> this
            showing == null && (url == null || (url != videoUrl && url == before)) -> copy(tv = state)
            // Between two videos the TV shows its player before it names the next one.
            showing != null && url == null && state.screen == RemoteTvScreen.Player ->
                copy(tv = tv.copy(playing = false), positionMs = position(now), heardAt = now)
            showing != null && url != showing && url != videoUrl -> endedBy(TvCastEnd.Stopped, now)
            else -> copy(tv = state, showing = url, positionMs = state.positionMs, heardAt = now)
        }
    }

    fun endedBy(reason: TvCastEnd, now: Long): TvCast = copy(ended = reason, positionMs = position(now), heardAt = now)

    /** What the TV is about to report, shown without waiting for it. */
    fun commanded(command: RemoteCommand, now: Long): TvCast {
        val here = copy(positionMs = position(now), heardAt = now)
        return when (command) {
            is RemoteCommand.Seek -> here.copy(positionMs = command.positionMs)
            is RemoteCommand.Skip -> here.copy(positionMs = (here.positionMs + command.deltaMs).coerceAtLeast(0))
            RemoteCommand.Play -> here.copy(tv = tv.copy(playing = true))
            RemoteCommand.Pause -> here.copy(tv = tv.copy(playing = false))
            else -> this
        }
    }

    /** Where the TV is now: it only reports its place every few seconds. */
    fun position(now: Long): Long {
        val moved = if (playing && tv.playing) (now - heardAt).coerceAtLeast(0) else 0
        val position = positionMs + moved
        return if (tv.durationMs > 0) position.coerceAtMost(tv.durationMs) else position
    }
}
