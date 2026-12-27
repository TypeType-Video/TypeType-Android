package dev.typetype.android.feature.player.twitch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.twitch.TwitchChatPreferences
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the player shows of a Twitch video besides its own controls: the delay of a live, and the way to its chat. */
@Stable
class TwitchPlayerChrome internal constructor(val live: Boolean, chatShown: () -> Boolean, val onToggleChat: () -> Unit) {
    var statsOpen by mutableStateOf(false)
    private val shown = chatShown
    val chatShown: Boolean get() = shown()
}

/** Null when the video is not from Twitch. */
internal val LocalTwitchPlayerChrome = compositionLocalOf<TwitchPlayerChrome?> { null }

@HiltViewModel
class TwitchPlayerChromeViewModel @Inject constructor(private val preferences: TwitchChatPreferences) : ViewModel() {
    val chatBesideVideo: StateFlow<Boolean> = preferences.chatBesideVideo.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun toggleChat() {
        viewModelScope.launch { preferences.setChatBesideVideo(!chatBesideVideo.value) }
    }
}

@Composable
internal fun rememberTwitchPlayerChrome(videoUrl: String, live: Boolean): TwitchPlayerChrome {
    val viewModel: TwitchPlayerChromeViewModel = hiltViewModel(key = "twitch-chrome")
    val shown by rememberUpdatedState(viewModel.chatBesideVideo.collectAsStateWithLifecycle().value)
    return remember(viewModel, videoUrl, live) { TwitchPlayerChrome(live, { shown }, viewModel::toggleChat) }
}
