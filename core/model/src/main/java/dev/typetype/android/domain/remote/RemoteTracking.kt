package dev.typetype.android.domain.remote

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile

/**
 * Follows a TV through its short absences: it leaves for a few seconds while it opens the app or changes network.
 * Ends with a single [RemoteTvEvent.Gone].
 */
fun RemoteControlRepository.track(deviceId: String): Flow<RemoteTvEvent> = flow {
    var patience = OPENING_MILLIS
    var absent = 0L
    while (true) {
        follow(deviceId)
            .catch { failure -> if (failure !is IOException && failure !is IllegalStateException) throw failure }
            .takeWhile { it is RemoteTvEvent.State }
            .filterIsInstance<RemoteTvEvent.State>()
            .collect { event ->
                absent = 0L
                patience = if (event.tv.screen == RemoteTvScreen.Standby) OPENING_MILLIS else LOST_MILLIS
                emit(event)
            }
        if (absent >= patience) break
        delay(RETRY_MILLIS)
        absent += RETRY_MILLIS
    }
    emit(RemoteTvEvent.Gone)
}

private const val OPENING_MILLIS = 20_000L
private const val LOST_MILLIS = 10_000L
private const val RETRY_MILLIS = 1_000L
