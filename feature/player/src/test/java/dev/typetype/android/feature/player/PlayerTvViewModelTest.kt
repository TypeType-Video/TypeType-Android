package dev.typetype.android.feature.player

import dev.typetype.android.R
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
class PlayerTvViewModelTest {
    private val url = "https://www.youtube.com/watch?v=x"
    private val salon = RemoteTv("tv-salon-0001", "Salon", RemoteTvScreen.Home, null, 0, 0, false)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theVideoStartsOnTheTvWhereItWasAndStopsHere() = runTest {
        val remote = FakeRemote(listOf(salon))
        val viewModel = viewModel(remote)
        viewModel.refresh()
        assertEquals(listOf(salon), viewModel.tvs.value)

        var paused = false
        viewModel.play(salon, url, 150_000) { paused = true }
        assertEquals(listOf(salon.deviceId to RemoteCommand.Open(url, 150_000)), remote.sent)
        assertEquals(true, paused)
        assertEquals(PlayerEvent.Tv(R.string.remote_playing_on, "Salon"), viewModel.events.first())
    }

    @Test
    fun aTvThatLeftLetsTheVideoGoOnHere() = runTest {
        val remote = FakeRemote(listOf(salon), RemoteSendResult.Offline)
        val viewModel = viewModel(remote)
        viewModel.refresh()
        remote.connected = emptyList()

        var paused = false
        viewModel.play(salon, url, null) { paused = true }
        assertEquals(false, paused)
        assertEquals(PlayerEvent.Tv(R.string.remote_gone), viewModel.events.first())
        assertEquals(emptyList<RemoteTv>(), viewModel.tvs.value)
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

        override fun follow(deviceId: String): Flow<RemoteTvEvent> = emptyFlow()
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
