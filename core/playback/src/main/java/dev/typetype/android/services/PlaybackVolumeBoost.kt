package dev.typetype.android.services

import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.SessionCommand
import kotlin.math.log10
import kotlin.math.roundToInt

object VolumeBoostGain {
    const val MAX = 3f

    fun millibels(gain: Float): Int = (2000 * log10(gain.coerceIn(1f, MAX))).roundToInt()
}

object PlaybackVolumeBoostCommand {
    const val ACTION = "dev.typetype.android.SET_VOLUME_BOOST"
    const val EXTRA_GAIN = "gain"

    val command = SessionCommand(ACTION, Bundle.EMPTY)

    fun arguments(gain: Float) = Bundle().apply { putFloat(EXTRA_GAIN, gain) }
}

// The gain above the system volume, as VLC does: LoudnessEnhancer raises the signal and compresses what would
// leave the sample range, so a loud passage is limited instead of clipped. Each new video starts back at 100 %.
@OptIn(markerClass = [UnstableApi::class])
internal class PlaybackVolumeBoost(private val player: ExoPlayer) : Player.Listener, AnalyticsListener {
    private var enhancer: LoudnessEnhancer? = null
    private var gain = 1f

    init {
        player.addListener(this)
        player.addAnalyticsListener(this)
    }

    fun set(next: Float) {
        gain = next.coerceIn(1f, VolumeBoostGain.MAX)
        apply()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = set(1f)

    override fun onAudioSessionIdChanged(eventTime: AnalyticsListener.EventTime, audioSessionId: Int) {
        release()
        apply()
    }

    fun close() {
        player.removeListener(this)
        player.removeAnalyticsListener(this)
        release()
    }

    private fun apply() {
        if (gain <= 1f) {
            enhancer?.enabled = false
            return
        }
        val session = player.audioSessionId.takeIf { it != C.AUDIO_SESSION_ID_UNSET } ?: return
        val effect = enhancer ?: runCatching { LoudnessEnhancer(session) }.getOrNull()?.also { enhancer = it } ?: return
        effect.setTargetGain(VolumeBoostGain.millibels(gain))
        effect.enabled = true
    }

    private fun release() {
        enhancer?.release()
        enhancer = null
    }
}
