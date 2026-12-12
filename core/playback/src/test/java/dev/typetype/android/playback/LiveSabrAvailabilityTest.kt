package dev.typetype.android.playback

import dev.typetype.android.domain.stream.StreamAudioSource
import dev.typetype.android.domain.stream.StreamPlaybackContract
import dev.typetype.android.domain.stream.StreamVideoSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveSabrAvailabilityTest {
    private var now = 1_000L
    private val live = SabrFixtures.sabrStream().copy(
        isLive = true,
        sabrVideoStreams = listOf(SabrFixtures.video(), SabrFixtures.video(itag = 313, height = 2160)),
    )

    @Test
    fun onlyALiveAboveItsPlaylistUsesSabr() {
        val availability = LiveSabrAvailability(SabrFixtures.SupportedCodecs) { now }

        assertTrue(availability.prefersSabr(live))
        assertFalse(availability.prefersSabr(live.copy(sabrVideoStreams = listOf(SabrFixtures.video()))))
    }

    @Test
    fun aDeviceThatCannotDecodeTheHigherQualitiesKeepsThePlaylist() {
        val availability = LiveSabrAvailability(UpTo1080) { now }

        assertFalse(availability.prefersSabr(live))
    }

    @Test
    fun aRefusedLiveKeepsItsPlaylistForAWhile() {
        val availability = LiveSabrAvailability(SabrFixtures.SupportedCodecs) { now }

        assertTrue(availability.refuse(live))
        assertFalse(availability.prefersSabr(live))
        now += 5 * 60_000L
        assertTrue(availability.prefersSabr(live))
    }

    @Test
    fun aVideoOrALiveAlreadyOnItsPlaylistHasNothingToFallBackTo() {
        val availability = LiveSabrAvailability(SabrFixtures.SupportedCodecs) { now }

        assertFalse(availability.refuse(live.copy(isLive = false)))
        assertFalse(availability.refuse(live.copy(playbackContract = StreamPlaybackContract.ProviderMedia)))
    }

    private object UpTo1080 : PlaybackCodecSupport {
        override fun video(source: StreamVideoSource) =
            if (source.height > 1080) DecoderSupport.Unsupported else DecoderSupport.Hardware

        override fun audio(source: StreamAudioSource) = DecoderSupport.Hardware
    }
}
