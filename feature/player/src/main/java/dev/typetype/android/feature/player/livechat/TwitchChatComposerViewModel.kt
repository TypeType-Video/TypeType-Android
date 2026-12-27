package dev.typetype.android.feature.player.livechat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatComposerState(val available: Boolean = false, val sending: Boolean = false, val failed: Boolean = false)

// Sending needs the linked Twitch account; without one the chat stays read-only, as for a guest on the web.
@HiltViewModel
class TwitchChatComposerViewModel @Inject constructor(
    private val accounts: TwitchAccountRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ChatComposerState())
    val state = _state.asStateFlow()
    private var login: String? = null

    fun start(videoUrl: String) {
        val channel = (TwitchUrls.parse(videoUrl) as? TwitchTarget.Live)?.login ?: return
        if (channel == login) return
        login = channel
        viewModelScope.launch {
            val linked = accounts.status().getOrNull()?.linked == true
            _state.update { it.copy(available = linked) }
        }
    }

    fun send(message: String, onSent: () -> Unit) {
        val channel = login ?: return
        val text = message.trim().takeIf { it.isNotEmpty() } ?: return
        _state.update { it.copy(sending = true, failed = false) }
        viewModelScope.launch {
            accounts.sendChat(channel, text).fold(
                onSuccess = {
                    _state.update { it.copy(sending = false) }
                    onSent()
                },
                onFailure = { _state.update { it.copy(sending = false, failed = true) } },
            )
        }
    }
}
