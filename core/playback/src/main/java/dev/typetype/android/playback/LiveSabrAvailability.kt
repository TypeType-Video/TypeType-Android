package dev.typetype.android.playback

import android.os.SystemClock
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.typetype.android.data.stream.LiveSabrChoice
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.stream.StreamPlaybackContract
import dev.typetype.android.domain.stream.qualityTier
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LiveSabrAvailability internal constructor(
    private val codecSupport: PlaybackCodecSupport,
    private val clock: () -> Long,
) : LiveSabrChoice {
    private val refusedAt = ConcurrentHashMap<String, Long>()

    @Inject
    constructor(codecSupport: DevicePlaybackCodecSupport) : this(codecSupport, SystemClock::elapsedRealtime)

    override fun prefersSabr(stream: Stream): Boolean {
        val refused = refusedAt[stream.id]
        if (refused != null && clock() - refused < REFUSAL_MS) return false
        return stream.sabrVideoStreams.any {
            it.qualityTier > HLS_LIVE_HEIGHT && codecSupport.video(it) != DecoderSupport.Unsupported
        }
    }

    fun refuse(stream: Stream): Boolean {
        if (!stream.isLive || stream.playbackContract != StreamPlaybackContract.ServerSabr) return false
        refusedAt[stream.id] = clock()
        return true
    }

    private companion object {
        const val HLS_LIVE_HEIGHT = 1080
        const val REFUSAL_MS = 5 * 60_000L
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface LiveSabrModule {
    @Binds
    fun bindLiveSabrChoice(availability: LiveSabrAvailability): LiveSabrChoice
}
