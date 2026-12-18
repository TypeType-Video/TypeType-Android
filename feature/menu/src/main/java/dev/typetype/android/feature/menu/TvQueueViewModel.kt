package dev.typetype.android.feature.menu

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteQueuedVideo
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class TvQueueChoice(val tvs: List<RemoteTv>, val video: Video, val next: Boolean)

data class TvQueueMessage(@param:StringRes val text: Int, val tv: String? = null)

@HiltViewModel
class TvQueueViewModel @Inject constructor(private val repository: RemoteControlRepository) : ViewModel() {
    private val _choice = MutableStateFlow<TvQueueChoice?>(null)
    val choice = _choice.asStateFlow()
    private val _messages = Channel<TvQueueMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun queue(video: Video, next: Boolean) {
        viewModelScope.launch {
            val tvs = repository.tvs().getOrElse {
                _messages.send(TvQueueMessage(R.string.remote_failed))
                return@launch
            }
            when (tvs.size) {
                0 -> _messages.send(TvQueueMessage(R.string.remote_none_title))
                1 -> send(tvs.single(), video, next)
                else -> _choice.value = TvQueueChoice(tvs, video, next)
            }
        }
    }

    fun choose(tv: RemoteTv) {
        val choice = _choice.value ?: return
        _choice.value = null
        viewModelScope.launch { send(tv, choice.video, choice.next) }
    }

    fun dismiss() {
        _choice.value = null
    }

    private suspend fun send(tv: RemoteTv, video: Video, next: Boolean) {
        val queued = RemoteQueuedVideo(video.url, video.title, video.uploaderName, video.thumbnailUrl, video.durationSeconds)
        val message = when (repository.send(tv.deviceId, RemoteCommand.Queue(queued, next))) {
            RemoteSendResult.Sent -> TvQueueMessage(if (next) R.string.remote_queued_next else R.string.remote_queued, tv.name)
            RemoteSendResult.Offline -> TvQueueMessage(R.string.remote_gone)
            RemoteSendResult.TooFast, RemoteSendResult.Failed -> TvQueueMessage(R.string.remote_send_failed)
        }
        _messages.send(message)
    }
}
