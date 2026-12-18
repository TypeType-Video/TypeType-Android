package dev.typetype.android.feature.player

import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.playback.LiveSabrAvailability
import dev.typetype.android.services.PlaybackRecoveryState
import dev.typetype.android.services.PlaybackRecoveryStatus
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

// A live that stops playing over SABR is loaded again, this time on its HLS playlist.
class LiveSabrFallback @Inject constructor(
    private val availability: LiveSabrAvailability,
    private val recovery: PlaybackRecoveryStatus,
) {
    internal fun observe(scope: CoroutineScope, player: () -> PlayerState, reload: (String) -> Unit) {
        scope.launch {
            recovery.state.filterIsInstance<PlaybackRecoveryState.GaveUp>().collect { failure ->
                val current = player()
                val stream = current.stream ?: return@collect
                if (failure.mediaId == current.videoUrl && take(stream)) reload(current.videoUrl)
            }
        }
    }

    internal fun take(stream: Stream): Boolean = availability.refuse(stream)
}
