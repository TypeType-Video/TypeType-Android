package dev.typetype.android.feature.player

import dev.typetype.android.domain.download.DownloadItem
import dev.typetype.android.domain.download.DownloadMediaMode
import dev.typetype.android.domain.download.DownloadProgress
import dev.typetype.android.domain.download.DownloadRepository
import dev.typetype.android.domain.download.DownloadSelection
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerVideoDownloadTest {
    private val url = "https://www.youtube.com/watch?v=x"
    private val state = MutableStateFlow(PlayerState(videoUrl = url))
    private val events = Channel<PlayerEvent>(Channel.BUFFERED)

    @Test
    fun theQueueIsAnnouncedOnce() = runTest {
        download {
            assertTrue(state.value.downloadInFlight)
            emit(DownloadProgress.Queued(cached = false))
            emit(DownloadProgress.Queued(cached = false))
        }

        assertEquals(PlayerEvent.DownloadQueued(false), events.tryReceive().getOrNull())
        assertTrue(events.tryReceive().isFailure)
        assertFalse(state.value.downloadInFlight)
    }

    @Test
    fun aFailureIsSaidAndFreesTheButton() = runTest {
        download { error("refused") }

        assertEquals(PlayerEvent.DownloadFailed, events.tryReceive().getOrNull())
        assertFalse(state.value.downloadInFlight)
    }

    @Test
    fun theNextVideoIsNotMarkedByTheLastOne() = runTest {
        download { state.value = PlayerState(videoUrl = "next", downloadInFlight = true) }

        assertTrue(state.value.downloadInFlight)
    }

    private suspend fun download(progress: suspend FlowCollector<DownloadProgress>.() -> Unit) =
        PlayerVideoDownload(FakeDownloads(flow(progress)), state, events).run(url, "Title", DownloadSelection(DownloadMediaMode.Audio))

    private class FakeDownloads(private val progress: Flow<DownloadProgress>) : DownloadRepository {
        override fun observeDownloads(): Flow<List<DownloadItem>> = emptyFlow()
        override fun refreshDownloads() = Unit
        override fun downloadVideo(videoUrl: String, title: String, selection: DownloadSelection) = progress
        override suspend fun openDownload(requestId: String) = Result.success(Unit)
        override suspend fun cancelDownload(requestId: String) = Result.success(Unit)
        override suspend fun retryDownload(requestId: String) = Result.success(Unit)
        override suspend fun removeDownload(requestId: String) = Result.success(Unit)
    }
}
