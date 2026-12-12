package dev.typetype.android.domain.stream

import dev.typetype.android.domain.feed.VideoBadgeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamLiveBadgeTest {
    @Test
    fun `a running live is live`() {
        assertEquals(VideoBadgeStatus.Live, stream(isLive = true, isLiveContent = true, durationSeconds = 0L).liveBadge())
    }

    @Test
    fun `an ended live is a replay, processed or not`() {
        assertEquals(VideoBadgeStatus.Replay, stream(isPostLive = true, durationSeconds = 0L).liveBadge())
        assertEquals(VideoBadgeStatus.Replay, stream(isLiveContent = true).liveBadge())
    }

    @Test
    fun `a plain video has no badge`() {
        assertEquals(null, stream().liveBadge())
    }

    private fun stream(
        isLive: Boolean = false,
        isPostLive: Boolean = false,
        isLiveContent: Boolean = false,
        durationSeconds: Long = 2_902L,
    ) = Stream(
        playbackContract = StreamPlaybackContract.entries.first(),
        id = "video",
        title = "Video",
        uploaderName = "Channel",
        uploaderAvatarUrl = "",
        uploaderUrl = "",
        uploaderSubscriberCount = -1L,
        uploaderVerified = false,
        thumbnailUrl = "",
        description = "",
        durationSeconds = durationSeconds,
        viewCount = 1L,
        likeCount = -1L,
        dislikeCount = -1L,
        uploadedAtMillis = -1L,
        hlsUrl = null,
        dashMpdUrl = null,
        progressiveUrl = null,
        serverDashManifestUrl = null,
        serverHlsManifestUrl = null,
        startPositionMillis = 0L,
        isLive = isLive,
        isPostLive = isPostLive,
        isLiveContent = isLiveContent,
    )
}
