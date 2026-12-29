package dev.typetype.android.feature.player

import dev.typetype.android.core.error.suspendRunCatching
import dev.typetype.android.domain.download.DownloadProgress
import dev.typetype.android.domain.download.DownloadRepository
import dev.typetype.android.domain.download.DownloadSelection
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class PlayerVideoDownload(
    private val repository: DownloadRepository,
    private val state: MutableStateFlow<PlayerState>,
    private val events: SendChannel<PlayerEvent>,
) {
    suspend fun run(url: String, title: String, selection: DownloadSelection) {
        setInFlight(url, true)
        var queuedSent = false
        suspendRunCatching {
            repository.downloadVideo(videoUrl = url, title = title, selection = selection).collect { progress ->
                when (progress) {
                    is DownloadProgress.Queued -> if (!queuedSent) {
                        queuedSent = true
                        events.send(PlayerEvent.DownloadQueued(progress.cached))
                    }
                    is DownloadProgress.Running -> Unit
                    is DownloadProgress.Enqueued -> events.send(PlayerEvent.DownloadEnqueued(progress.fileName))
                }
            }
        }.onFailure { events.send(PlayerEvent.DownloadFailed) }
        setInFlight(url, false)
    }

    private fun setInFlight(url: String, inFlight: Boolean) =
        state.update { if (it.videoUrl == url) it.copy(downloadInFlight = inFlight) else it }
}
