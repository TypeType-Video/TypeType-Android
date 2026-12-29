package dev.typetype.android.feature.menu

import dev.typetype.android.R
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteQueuedVideo
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import dev.typetype.android.domain.remote.RemoteTvScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TvQueueViewModelTest {
    private val salon = RemoteTv("tv-salon-0001", "Salon", RemoteTvScreen.Player, null, 0, 0, true)
    private val chambre = RemoteTv("tv-chambre-01", "Chambre", RemoteTvScreen.Home, null, 0, 0, false)
    private val video = Video(
        id = "x", url = "https://www.youtube.com/watch?v=x", title = "Long video", thumbnailUrl = "https://i.ytimg.com/vi/x/hq.jpg",
        uploaderName = "Someone", uploaderUrl = "", uploaderAvatarUrl = "", uploaderVerified = false, durationSeconds = 5400,
        isLive = false, viewCount = 0, uploadedAtMillis = 0, isShortFormContent = false, shortDescription = null,
    )

    private class FakeRepository(private val tvs: List<RemoteTv>) : RemoteControlRepository {
        val sent = mutableListOf<Pair<String, RemoteCommand>>()

        override val tvKnown: Flow<Boolean> = flowOf(tvs.isNotEmpty())

        override suspend fun tvs(): Result<List<RemoteTv>> = Result.success(tvs)

        override suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult {
            sent += deviceId to command
            return RemoteSendResult.Sent
        }

        override fun follow(deviceId: String): Flow<RemoteTvEvent> = emptyFlow()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun evenTheOnlyTvIsChosenFirst() = runTest {
        val repository = FakeRepository(listOf(salon))
        val viewModel = TvQueueViewModel(repository)
        viewModel.queue(video, next = true)
        assertEquals(emptyList<Pair<String, RemoteCommand>>(), repository.sent)
        viewModel.choose(salon)
        val queued = RemoteQueuedVideo(video.url, "Long video", "Someone", "https://i.ytimg.com/vi/x/hq.jpg", 5400)
        assertEquals(listOf(salon.deviceId to RemoteCommand.Queue(queued, next = true)), repository.sent)
        assertEquals(TvQueueMessage(R.string.remote_queued_next, "Salon"), viewModel.messages.first())
        assertNull(viewModel.choice.value)
    }

    @Test
    fun severalTvsAskWhichOneFirst() = runTest {
        val repository = FakeRepository(listOf(salon, chambre))
        val viewModel = TvQueueViewModel(repository)
        viewModel.queue(video, next = false)
        assertEquals(listOf(salon, chambre), viewModel.choice.value?.tvs)
        assertEquals(emptyList<Pair<String, RemoteCommand>>(), repository.sent)
        viewModel.choose(chambre)
        assertEquals(chambre.deviceId, repository.sent.single().first)
        assertEquals(false, (repository.sent.single().second as RemoteCommand.Queue).next)
        assertEquals(TvQueueMessage(R.string.remote_queued, "Chambre"), viewModel.messages.first())
        assertNull(viewModel.choice.value)
    }

    @Test
    fun noTvSaysSo() = runTest {
        val repository = FakeRepository(emptyList())
        val viewModel = TvQueueViewModel(repository)
        viewModel.queue(video, next = false)
        assertEquals(TvQueueMessage(R.string.remote_none_title), viewModel.messages.first())
        assertEquals(emptyList<Pair<String, RemoteCommand>>(), repository.sent)
    }
}
