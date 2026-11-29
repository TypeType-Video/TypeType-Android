package dev.typetype.android.feature.remote

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.core.ui.navigation.RemoteRoute
import dev.typetype.android.domain.remote.RemoteCommand
import dev.typetype.android.domain.remote.RemoteControlRepository
import dev.typetype.android.domain.remote.RemoteSendResult
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvEvent
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RemoteUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val tvs: List<RemoteTv> = emptyList(),
    val selected: RemoteTv? = null,
    val gone: Boolean = false,
    val pendingVideoUrl: String? = null,
    val sendFailed: Boolean = false,
)

sealed interface RemoteAction {
    data object Refresh : RemoteAction
    data class Select(val tv: RemoteTv) : RemoteAction
    data object Leave : RemoteAction
    data class Send(val command: RemoteCommand) : RemoteAction
    data class Search(val text: String) : RemoteAction
    data class Rename(val tv: RemoteTv, val name: String) : RemoteAction
}

@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val repository: RemoteControlRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(RemoteUiState(pendingVideoUrl = savedStateHandle.toRoute<RemoteRoute>().videoUrl))
    val state = _state.asStateFlow()
    private var followJob: Job? = null
    private var searchJob: Job? = null

    init {
        refresh()
    }

    fun onAction(action: RemoteAction) {
        when (action) {
            RemoteAction.Refresh -> refresh()
            is RemoteAction.Select -> select(action.tv)
            RemoteAction.Leave -> leave()
            is RemoteAction.Send -> send(action.command)
            is RemoteAction.Search -> search(action.text)
            is RemoteAction.Rename -> rename(action.tv, action.name)
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, failed = false) }
            repository.tvs().fold(
                onSuccess = { tvs ->
                    _state.update { it.copy(loading = false, tvs = tvs) }
                    // With a single TV on, there is nothing to choose.
                    if (tvs.size == 1 && _state.value.selected == null) select(tvs.single())
                },
                onFailure = { _state.update { it.copy(loading = false, failed = true) } },
            )
        }
    }

    private fun select(tv: RemoteTv) {
        followJob?.cancel()
        _state.update { it.copy(selected = tv, gone = false, sendFailed = false) }
        _state.value.pendingVideoUrl?.let { url ->
            _state.update { it.copy(pendingVideoUrl = null) }
            send(RemoteCommand.Open(url), tv.deviceId)
        }
        followJob = viewModelScope.launch {
            try {
                repository.follow(tv.deviceId).collect { event ->
                    when (event) {
                        is RemoteTvEvent.State -> _state.update { it.copy(selected = event.tv) }
                        RemoteTvEvent.Gone -> _state.update { it.copy(gone = true) }
                    }
                }
            } catch (_: IOException) {
                _state.update { it.copy(gone = true) }
            } catch (_: IllegalStateException) {
                _state.update { it.copy(gone = true) }
            }
        }
    }

    private fun leave() {
        followJob?.cancel()
        _state.update { it.copy(selected = null, gone = false) }
        refresh()
    }

    private fun send(command: RemoteCommand, deviceId: String? = _state.value.selected?.deviceId) {
        val target = deviceId ?: return
        viewModelScope.launch {
            when (repository.send(target, command)) {
                RemoteSendResult.Sent, RemoteSendResult.TooFast -> _state.update { it.copy(sendFailed = false) }
                RemoteSendResult.Offline -> _state.update { it.copy(gone = true) }
                RemoteSendResult.Failed -> _state.update { it.copy(sendFailed = true) }
            }
        }
    }

    // Typing sends the whole text after a short pause, so the TV searches once per word, not once per letter.
    private fun search(text: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_PAUSE_MILLIS)
            send(RemoteCommand.Type(text))
        }
    }

    private fun rename(tv: RemoteTv, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        send(RemoteCommand.Rename(clean), tv.deviceId)
        _state.update { state ->
            state.copy(tvs = state.tvs.map { if (it.deviceId == tv.deviceId) it.copy(name = clean) else it })
        }
    }

    private companion object {
        const val SEARCH_PAUSE_MILLIS = 450L
    }
}
