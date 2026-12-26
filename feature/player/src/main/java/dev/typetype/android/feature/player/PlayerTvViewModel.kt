package dev.typetype.android.feature.player

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.data.account.AccountScopeProvider
import dev.typetype.android.domain.account.AccountRepository
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** The TVs the open video can go to, and what became of the last one it was sent to. */
@HiltViewModel
class PlayerTvViewModel @Inject constructor(
    private val remote: RemoteControlRepository,
    private val accountScope: AccountScopeProvider,
    private val accounts: AccountRepository,
) : ViewModel() {
    private val _tvs = MutableStateFlow<List<RemoteTv>>(emptyList())
    val tvs = _tvs.asStateFlow()
    private val _events = Channel<PlayerEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun play(tv: RemoteTv, videoUrl: String, positionMs: Long?, onPlaying: () -> Unit) {
        viewModelScope.launch {
            when (remote.send(tv.deviceId, RemoteCommand.Open(videoUrl, positionMs))) {
                RemoteSendResult.Sent -> {
                    onPlaying()
                    tell(R.string.remote_playing_on, tv.name)
                }
                RemoteSendResult.Offline -> {
                    tell(R.string.remote_gone)
                    load()
                }
                RemoteSendResult.TooFast, RemoteSendResult.Failed -> tell(R.string.remote_send_failed)
            }
        }
    }

    private suspend fun load() {
        _tvs.value = if (signedIn()) remote.tvs().getOrDefault(emptyList()) else emptyList()
    }

    private suspend fun signedIn(): Boolean = combine(accountScope.observe(), accounts.observeAccounts()) { scope, known ->
        scope != null && known.any { it.serverId == scope.serverId && it.id == scope.accountId && !it.isGuest }
    }.first()

    private suspend fun tell(@StringRes text: Int, tv: String? = null) = _events.send(PlayerEvent.Tv(text, tv))
}

/** Where the TV starts the video, or null when it should decide by itself: a live, the very start or the very end. */
internal fun tvStartPosition(positionMs: Long, durationMs: Long, isLive: Boolean): Long? = when {
    isLive || positionMs < BARELY_STARTED_MS -> null
    durationMs > 0 && positionMs > durationMs - NEARLY_OVER_MS -> null
    else -> positionMs
}

private const val BARELY_STARTED_MS = 3_000L
private const val NEARLY_OVER_MS = 5_000L
