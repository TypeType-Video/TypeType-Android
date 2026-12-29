package dev.typetype.android.feature.remote

import androidx.lifecycle.SavedStateHandle
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteKey
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import dev.typetype.android.domain.remote.RemoteTvScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val salon = RemoteTv("tv-salon-0001", "Salon", RemoteTvScreen.Home, null, 0, 0, false)
    private val chambre = RemoteTv("tv-chambre-01", "Chambre", RemoteTvScreen.Home, null, 0, 0, false)

    private class FakeRepository(private val tvs: List<RemoteTv>) : RemoteControlRepository {
        val sent = mutableListOf<Pair<String, RemoteCommand>>()
        val events = MutableSharedFlow<RemoteTvEvent>()
        var result = RemoteSendResult.Sent
        var left = false

        override val tvKnown: Flow<Boolean> = flowOf(tvs.isNotEmpty())

        override suspend fun tvs(): Result<List<RemoteTv>> = Result.success(tvs)

        override suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult {
            sent += deviceId to command
            return result
        }

        override fun follow(deviceId: String): Flow<RemoteTvEvent> = if (left) flowOf(RemoteTvEvent.Gone) else events
    }

    private fun viewModel(repository: FakeRepository, videoUrl: String? = null) =
        RemoteViewModel(repository, SavedStateHandle(if (videoUrl == null) emptyMap() else mapOf("videoUrl" to videoUrl)))

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aSingleTvIsTakenButAVideoFromTheMenuWaitsForTheChoice() = runTest(dispatcher) {
        val alone = viewModel(FakeRepository(listOf(salon)))
        advanceUntilIdle()
        assertEquals(salon, alone.state.value.selected)

        val repository = FakeRepository(listOf(salon))
        val model = viewModel(repository, "https://www.youtube.com/watch?v=x")
        advanceUntilIdle()
        assertNull(model.state.value.selected)
        model.onAction(RemoteAction.Select(salon))
        advanceUntilIdle()
        assertNull(model.state.value.pendingVideoUrl)
        assertEquals(listOf(salon.deviceId to RemoteCommand.Open("https://www.youtube.com/watch?v=x")), repository.sent)
    }

    @Test
    fun withTwoTvsTheVideoWaitsForTheChosenOne() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(salon, chambre))
        val model = viewModel(repository, "https://www.youtube.com/watch?v=x")
        advanceUntilIdle()
        assertNull(model.state.value.selected)
        assertTrue(repository.sent.isEmpty())
        model.onAction(RemoteAction.Select(chambre))
        advanceUntilIdle()
        assertEquals(listOf(chambre.deviceId to RemoteCommand.Open("https://www.youtube.com/watch?v=x")), repository.sent)
    }

    @Test
    fun typingSendsTheTextOnceTheFingersPause() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(salon))
        val model = viewModel(repository)
        advanceUntilIdle()
        model.onAction(RemoteAction.Search("lo"))
        advanceTimeBy(200)
        model.onAction(RemoteAction.Search("lofi"))
        advanceUntilIdle()
        assertEquals(listOf(salon.deviceId to RemoteCommand.Type("lofi")), repository.sent)
    }

    @Test
    fun theControllerFollowsTheScreenOfTheTvUntilItLeaves() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(salon))
        val model = viewModel(repository)
        advanceUntilIdle()
        repository.events.emit(RemoteTvEvent.State(salon.copy(screen = RemoteTvScreen.Player, playing = true)))
        advanceUntilIdle()
        assertEquals(RemoteTvScreen.Player, model.state.value.selected?.screen)
        assertFalse(model.state.value.gone)
        repository.left = true
        repository.events.emit(RemoteTvEvent.Gone)
        advanceTimeBy(2_000)
        assertFalse(model.state.value.gone)
        advanceUntilIdle()
        assertTrue(model.state.value.gone)
    }

    @Test
    fun anOfflineTvIsGoneAndAFailedSendIsShown() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(salon))
        val model = viewModel(repository)
        advanceUntilIdle()
        repository.result = RemoteSendResult.Failed
        model.onAction(RemoteAction.Send(RemoteCommand.Press(RemoteKey.VolumeUp)))
        advanceUntilIdle()
        assertTrue(model.state.value.sendFailed)
        repository.result = RemoteSendResult.Offline
        model.onAction(RemoteAction.Send(RemoteCommand.Pause))
        advanceUntilIdle()
        assertTrue(model.state.value.gone)
    }

    @Test
    fun aRenameIsSentTrimmedAndABlankOneIsDropped() = runTest(dispatcher) {
        val repository = FakeRepository(listOf(salon, chambre))
        val model = viewModel(repository)
        advanceUntilIdle()
        model.onAction(RemoteAction.Rename(chambre, "   "))
        model.onAction(RemoteAction.Rename(chambre, "  Bureau "))
        advanceUntilIdle()
        assertEquals(listOf(chambre.deviceId to RemoteCommand.Rename("Bureau")), repository.sent)
        assertEquals(listOf("Salon", "Bureau"), model.state.value.tvs.map { it.name })
    }
}
