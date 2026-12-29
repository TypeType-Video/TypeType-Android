package dev.typetype.android.domain.remote

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteTrackingTest {
    private fun tv(screen: RemoteTvScreen) = RemoteTv("tv-salon-0001", "Salon", screen, null, 0, 0, false)

    private class Attempts(private val attempts: List<Flow<RemoteTvEvent>>) : RemoteControlRepository {
        var asked = 0

        override val tvKnown: Flow<Boolean> = flowOf(true)

        override suspend fun tvs(): Result<List<RemoteTv>> = Result.success(emptyList())

        override suspend fun send(deviceId: String, command: RemoteCommand) = RemoteSendResult.Sent

        override fun follow(deviceId: String): Flow<RemoteTvEvent> = attempts.getOrElse(asked++) { flowOf(RemoteTvEvent.Gone) }
    }

    @Test
    fun aTvThatOpensTheAppIsNotGone() = runTest {
        val closed = RemoteTvEvent.State(tv(RemoteTvScreen.Standby))
        val open = RemoteTvEvent.State(tv(RemoteTvScreen.Player))
        val repository = Attempts(
            listOf(
                flowOf(closed, RemoteTvEvent.Gone),
                flowOf(RemoteTvEvent.Gone),
                flow { throw IOException("cut") },
                flowOf(open, RemoteTvEvent.Gone),
            ),
        )
        assertEquals(listOf(closed, open, RemoteTvEvent.Gone), repository.track("tv-salon-0001").toList())
        assertEquals(3_000L + 10_000L, currentTime)
    }

    @Test
    fun aClosedTvThatNeverComesBackGetsMoreTime() = runTest {
        val closed = RemoteTvEvent.State(tv(RemoteTvScreen.Standby))
        val repository = Attempts(listOf(flowOf(closed, RemoteTvEvent.Gone)))
        assertEquals(listOf(closed, RemoteTvEvent.Gone), repository.track("tv-salon-0001").toList())
        assertEquals(20_000L, currentTime)
    }
}
