package dev.typetype.android.feature.player.livechat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.twitch.EmoteTab
import dev.typetype.android.domain.twitch.TwitchAccountRepository
import dev.typetype.android.domain.twitch.TwitchChatPreferences
import dev.typetype.android.domain.twitch.TwitchEmoteGroups
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EmotePanelState(
    val tabs: Map<EmoteTab, List<ChatEmote>> = emptyMap(),
    val known: Map<String, ChatEmote> = emptyMap(),
    val query: String = "",
    val found: List<ChatEmote> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class TwitchEmotePanelViewModel @Inject constructor(
    private val accounts: TwitchAccountRepository,
    private val preferences: TwitchChatPreferences,
) : ViewModel() {
    private val account = MutableStateFlow<List<ChatEmote>?>(null)
    private val thirdParty = MutableStateFlow<Map<String, ChatEmote>>(emptyMap())
    private val recent = MutableStateFlow<List<String>>(emptyList())
    private val query = MutableStateFlow("")
    private var login: String? = null
    private var refused = false

    private val sorted = combine(account, thirdParty, recent) { own, shared, names ->
        val known = TwitchEmoteGroups.known(own.orEmpty(), shared.values)
        EmotePanelState(TwitchEmoteGroups.of(known, names), known, loading = own == null)
    }

    val state: StateFlow<EmotePanelState> = combine(sorted, query) { emotes, asked ->
        emotes.copy(query = asked, found = TwitchEmoteGroups.search(emotes.known.values, asked))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_MS), EmotePanelState())

    fun start(channel: String, shared: Map<String, ChatEmote>) {
        thirdParty.value = shared
        if (login == channel) return
        login = channel
        load(channel)
    }

    private fun load(channel: String) {
        account.value = null
        viewModelScope.launch {
            val own = accounts.emotes(channel)
            if (login != channel) return@launch
            refused = own.isFailure
            account.value = own.getOrDefault(emptyList())
        }
    }

    fun opened() {
        query.value = ""
        // Read once per opening: sorted again at each choice, the emotes would move under the finger.
        viewModelScope.launch { recent.value = preferences.recentEmotes.first() }
        if (refused) login?.let(::load)
    }

    fun search(text: String) {
        query.value = text
    }

    fun picked(emote: ChatEmote) {
        viewModelScope.launch { preferences.noteEmote(emote.name) }
    }

    private companion object {
        const val KEEP_MS = 5_000L
    }
}
