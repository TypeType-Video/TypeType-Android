package dev.typetype.android.feature.player

import dev.typetype.android.data.account.AccountScope
import dev.typetype.android.data.account.AccountScopeProvider
import dev.typetype.android.domain.account.Account
import dev.typetype.android.domain.account.AccountRepository
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import dev.typetype.android.domain.remote.RemoteTvScreen
import dev.typetype.android.domain.remote.RemoteTvVideo
import dev.typetype.android.feature.player.tv.TvCastEnd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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
class PlayerTvViewModelTest {
    private val url = "https://www.youtube.com/watch?v=x"
    private val salon = RemoteTv("tv-salon-0001", "Salon", RemoteTvScreen.Home, null, 0, 0, false)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theVideoGoesToTheTvAndIsFollowedThere() = runTest {
        val remote = FakeRemote(listOf(salon))
        val viewModel = viewModel(remote)
        viewModel.play(salon, url, 150_000)
        assertEquals(listOf(salon.deviceId to RemoteCommand.Open(url, 150_000)), remote.sent)
        assertEquals(true, viewModel.cast.value?.opening)

        remote.events.emit(RemoteTvEvent.State(playing(url)))
        assertEquals(true, viewModel.cast.value?.playing)
        viewModel.command(RemoteCommand.Pause)
        assertEquals(false, viewModel.cast.value?.tv?.playing)
        assertEquals(salon.deviceId to RemoteCommand.Pause, remote.sent.last())
        viewModel.unfollow()
    }

    @Test
    fun aTvThatLeftOrRefusedSaysSo() = runTest {
        val gone = viewModel(FakeRemote(listOf(salon), RemoteSendResult.Offline))
        gone.play(salon, url, null)
        assertEquals(TvCastEnd.Gone, gone.cast.value?.ended)
        val refused = viewModel(FakeRemote(listOf(salon), RemoteSendResult.Failed))
        refused.play(salon, url, null)
        assertEquals(TvCastEnd.Unreachable, refused.cast.value?.ended)
        assertNull(refused.takeBack())
    }

    @Test
    fun theProgressBelongsToTheTvUntilTheVideoComesBack() = runTest {
        val remote = FakeRemote(listOf(salon))
        val viewModel = viewModel(remote)
        assertEquals(false, viewModel.playsElsewhere(url))
        viewModel.play(salon, url, 150_000)
        remote.events.emit(RemoteTvEvent.State(playing(url).copy(playing = false)))
        assertEquals(true, viewModel.playsElsewhere(url))
        assertEquals(60_000L, viewModel.takeBack())
        assertEquals(salon.deviceId to RemoteCommand.Pause, remote.sent.last())
        assertEquals(false, viewModel.playsElsewhere(url))

        viewModel.play(salon, url, 150_000)
        viewModel.onVideo("https://www.youtube.com/watch?v=next")
        assertNull(viewModel.cast.value)
        assertEquals(true, viewModel.playsElsewhere(url))
        viewModel.onVideo(url)
        assertEquals(false, viewModel.playsElsewhere(url))
    }

    @Test
    fun anotherTvTakesTheVideoFromTheFirst() = runTest {
        val remote = FakeRemote(listOf(salon))
        val viewModel = viewModel(remote)
        viewModel.play(salon, url, null)
        viewModel.play(salon.copy(deviceId = "tv-chambre-01"), url, null)
        assertEquals(
            listOf(
                salon.deviceId to RemoteCommand.Open(url),
                salon.deviceId to RemoteCommand.Pause,
                "tv-chambre-01" to RemoteCommand.Open(url),
            ),
            remote.sent,
        )
        viewModel.unfollow()
    }

    @Test
    fun aGuestNeverAsksForTvs() = runTest {
        val remote = FakeRemote(listOf(salon))
        val viewModel = viewModel(remote, guest = true)
        viewModel.refresh()
        assertEquals(0, remote.asked)
        assertEquals(emptyList<RemoteTv>(), viewModel.tvs.value)
    }

    @Test
    fun theTvDecidesForALiveTheStartAndTheEnd() {
        assertEquals(150_000L, tvStartPosition(150_000, 600_000, isLive = false))
        assertEquals(150_000L, tvStartPosition(150_000, 0, isLive = false))
        assertNull(tvStartPosition(150_000, 600_000, isLive = true))
        assertNull(tvStartPosition(2_000, 600_000, isLive = false))
        assertNull(tvStartPosition(597_000, 600_000, isLive = false))
    }

    private fun playing(url: String) = salon.copy(
        screen = RemoteTvScreen.Player,
        video = RemoteTvVideo(url, "A video", "Someone", null),
        positionMs = 60_000,
        durationMs = 600_000,
        playing = true,
    )

    private fun viewModel(remote: RemoteControlRepository, guest: Boolean = false) =
        PlayerTvViewModel(remote, FakeScope, FakeAccounts(guest))

    private class FakeRemote(
        var connected: List<RemoteTv>,
        private val answer: RemoteSendResult = RemoteSendResult.Sent,
    ) : RemoteControlRepository {
        val sent = mutableListOf<Pair<String, RemoteCommand>>()
        var asked = 0

        override val tvKnown: Flow<Boolean> = flowOf(true)

        override suspend fun tvs(): Result<List<RemoteTv>> {
            asked++
            return Result.success(connected)
        }

        override suspend fun send(deviceId: String, command: RemoteCommand): RemoteSendResult {
            sent += deviceId to command
            return answer
        }

        val events = MutableSharedFlow<RemoteTvEvent>()

        override fun follow(deviceId: String): Flow<RemoteTvEvent> = events
    }

    private object FakeScope : AccountScopeProvider {
        private val scope = AccountScope("server", "account")

        override fun observe(): Flow<AccountScope?> = flowOf(scope)

        override suspend fun require(): AccountScope = scope

        override suspend fun verify(expected: AccountScope) = check(expected == scope)
    }

    private class FakeAccounts(private val guest: Boolean) : AccountRepository {
        override fun observeAccounts(): Flow<List<Account>> = flowOf(listOf(ACCOUNT.copy(isGuest = guest)))

        override suspend fun select(serverId: String, accountId: String) = Result.success(Unit)

        override suspend fun forget(serverId: String, accountId: String) = Result.success(Unit)
    }

    private companion object {
        val ACCOUNT = Account("server", "account", "someone", null, null, null, null, isGuest = false, lastUsedAt = 0)
    }
}
