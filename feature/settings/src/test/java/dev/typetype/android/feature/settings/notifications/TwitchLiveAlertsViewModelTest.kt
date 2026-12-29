package dev.typetype.android.feature.settings.notifications

import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchAccountStatus
import dev.typetype.android.domain.twitch.TwitchChannel
import dev.typetype.android.domain.twitch.TwitchLinkCode
import dev.typetype.android.domain.twitch.TwitchLinkPoll
import dev.typetype.android.domain.twitch.TwitchLiveAlerts
import dev.typetype.android.domain.twitch.TwitchLiveAlertsRepository
import dev.typetype.android.domain.twitch.TwitchPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TwitchLiveAlertsViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theSwitchStaysHiddenWithoutALinkedTwitchAccount() {
        val viewModel = TwitchLiveAlertsViewModel(Accounts(linked = false), Alerts())

        assertFalse(viewModel.state.value.available)
    }

    @Test
    fun turningAlertsOffReachesTheServer() {
        val alerts = Alerts()
        val viewModel = TwitchLiveAlertsViewModel(Accounts(linked = true), alerts)

        viewModel.toggle()

        assertEquals(listOf(false), alerts.sent)
        assertFalse(viewModel.state.value.enabled)
        assertFalse(viewModel.state.value.failed)
    }

    @Test
    fun aRefusedChangeGoesBackAndSaysSo() {
        val viewModel = TwitchLiveAlertsViewModel(Accounts(linked = true), Alerts(fail = true))

        viewModel.toggle()

        assertTrue(viewModel.state.value.enabled)
        assertTrue(viewModel.state.value.failed)
    }

    private class Alerts(private val fail: Boolean = false) : TwitchLiveAlertsRepository {
        val sent = mutableListOf<Boolean>()

        override suspend fun settings() = Result.success(TwitchLiveAlerts(enabled = true, mutedChannels = emptySet()))

        override suspend fun setEnabled(enabled: Boolean): Result<Unit> {
            sent += enabled
            return if (fail) Result.failure(IllegalStateException("refused")) else Result.success(Unit)
        }

        override suspend fun setChannel(login: String, enabled: Boolean) = Result.success(Unit)
    }

    private class Accounts(private val linked: Boolean) : TwitchAccountRepository {
        override suspend fun status() = Result.success(TwitchAccountStatus(linked, "viewer"))

        override suspend fun start(): Result<TwitchLinkCode> = unused()

        override suspend fun poll(deviceCode: String): Result<TwitchLinkPoll> = unused()

        override suspend fun unlink(): Result<Unit> = unused()

        override suspend fun followedLives(cursor: String?): Result<TwitchPage<TwitchChannel>> = unused()

        override suspend fun followedVideos(cursor: String?): Result<TwitchPage<Video>> = unused()

        override suspend fun followedChannels(cursor: String?): Result<TwitchPage<TwitchChannel>> = unused()

        override suspend fun isFollowing(login: String): Result<Boolean> = unused()

        override suspend fun setFollowing(login: String, follow: Boolean): Result<Unit> = unused()

        override suspend fun emotes(login: String): Result<List<ChatEmote>> = unused()

        override suspend fun sendChat(login: String, message: String): Result<Unit> = unused()

        override suspend fun votePoll(pollId: String, choiceId: String): Result<Unit> = unused()

        private fun <T> unused(): Result<T> = Result.failure(UnsupportedOperationException())
    }
}
