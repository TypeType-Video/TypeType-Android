package dev.typetype.android.feature.player

import android.app.Activity
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import dev.typetype.android.domain.twitch.LiveRecording
import dev.typetype.android.feature.player.components.applyAutoEnterPipParams
import dev.typetype.android.feature.player.components.pipAspectRatio
import kotlinx.coroutines.delay

@Composable
internal fun PlayerProgressEffects(
    controller: MediaController?,
    activity: Activity?,
    durationMillis: Long,
    live: PlayerLive?,
    audioOnlyAvailable: Boolean,
    pipSourceRect: Rect?,
    onSaveProgress: (videoUrl: String, positionMillis: Long) -> Unit,
) {
    val latestSave by rememberUpdatedState(onSaveProgress)
    val latestDuration by rememberUpdatedState(durationMillis)
    val latestLive by rememberUpdatedState(live)
    val livePlayed = remember(live) { BooleanArray(1) }
    // The controller outlives a video change, so the position and the video it belongs to are always read from
    // the same player state; reading the screen's current URL here would file the old position under the new video.
    // A live saves the spot of its recording instead, and a recording still growing has no end to stop at.
    val saveCurrent: (Player) -> Unit = { player ->
        val item = player.currentMediaItem
        val current = latestLive?.takeIf { item != null && item.mediaId == it.url }
        val sample = if (current != null) {
            current.recording?.takeIf { livePlayed[0] }?.let { liveRecordingSample(it, System.currentTimeMillis()) }
        } else {
            val playerDuration = when {
                player.isCurrentMediaItemDynamic -> 0L
                else -> player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: latestDuration
            }
            playerProgressSample(item, player.currentPosition, playerDuration)
        }
        sample?.let { latestSave(it.videoUrl, it.positionMillis) }
    }

    LaunchedEffect(controller) {
        while (true) {
            delay(PROGRESS_INTERVAL_MILLIS)
            val current = controller ?: continue
            if (current.isPlaying) {
                livePlayed[0] = true
                saveCurrent(current)
            }
        }
    }

    DisposableEffect(controller, audioOnlyAvailable, pipSourceRect) {
        val current = controller
        if (current == null) {
            onDispose { }
        } else {
            val applyPip = { isPlaying: Boolean ->
                applyAutoEnterPipParams(
                    activity,
                    autoEnter = isPlaying,
                    aspectRatio = current.pipAspectRatio(),
                    isPlaying = isPlaying,
                    audioOnlyAvailable = audioOnlyAvailable,
                    sourceRect = pipSourceRect,
                )
            }
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    applyPip(isPlaying)
                    if (isPlaying) livePlayed[0] = true else saveCurrent(current)
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) = applyPip(current.isPlaying)

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    discontinuityProgressSample(oldPosition, newPosition, reason, latestDuration)
                        ?.takeUnless { it.videoUrl == latestLive?.url }
                        ?.let { latestSave(it.videoUrl, it.positionMillis) }
                }
            }
            current.addListener(listener)
            applyPip(current.isPlaying)
            onDispose {
                saveCurrent(current)
                current.removeListener(listener)
                applyAutoEnterPipParams(activity, false)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                controller?.let(saveCurrent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

internal data class PlayerLive(val url: String, val recording: LiveRecording?)

private const val PROGRESS_INTERVAL_MILLIS = 10_000L
