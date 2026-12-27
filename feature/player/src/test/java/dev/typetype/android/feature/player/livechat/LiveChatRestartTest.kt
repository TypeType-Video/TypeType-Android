package dev.typetype.android.feature.player.livechat

import dev.typetype.android.domain.livechat.LiveChatEvent
import dev.typetype.android.domain.livechat.LiveChatRepository
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchRepository
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LiveChatRestartTest {
    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aStoppedChatThatEndsLateDoesNotSpeakOverTheNewOne() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = LiveChatViewModel(SlowToStop(), unused<TwitchRepository>(), unused<TwitchAccountRepository>())
        viewModel.start(URL)
        runCurrent()

        viewModel.start(URL)
        advanceTimeBy(5_000)

        assertEquals(LiveChatStatus.Live, viewModel.state.value.status)
        viewModel.stop()
    }

    private class SlowToStop : LiveChatRepository {
        private var opened = 0

        override fun connect(videoUrl: String): Flow<LiveChatEvent> = flow {
            val first = opened++ == 0
            emit(LiveChatEvent.Connected)
            if (first) {
                withContext(NonCancellable) {
                    delay(1_000)
                    throw IOException("closed")
                }
            }
            awaitCancellation()
        }
    }

    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ -> error(method.name) } as T

    private companion object {
        const val URL = "https://www.youtube.com/watch?v=aaaaaaaaaaa"
    }
}
