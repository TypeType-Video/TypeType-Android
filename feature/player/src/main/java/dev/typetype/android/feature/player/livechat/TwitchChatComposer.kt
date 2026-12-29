package dev.typetype.android.feature.player.livechat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.twitch.TwitchChatAssets
import dev.typetype.android.domain.twitch.TwitchEmoteGroups
import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls

@Composable
internal fun TwitchChatComposer(videoUrl: String, assets: TwitchChatAssets) {
    val viewModel: TwitchChatComposerViewModel = hiltViewModel(key = "chat-composer")
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, videoUrl) { viewModel.start(videoUrl) }
    if (!state.available) return
    val draft = rememberSaveable(videoUrl, saver = TextFieldState.Saver) { TextFieldState() }
    var emotesOpen by rememberSaveable(videoUrl) { mutableStateOf(false) }
    val login = (TwitchUrls.parse(videoUrl) as? TwitchTarget.Live)?.login.orEmpty()
    val panel: TwitchEmotePanelViewModel = hiltViewModel(key = "chat-emotes")
    val emotes by panel.state.collectAsStateWithLifecycle()
    LaunchedEffect(panel, login, assets) { panel.start(login, assets.emotes) }
    val focus = LocalFocusManager.current
    BackHandler(enabled = emotesOpen) { emotesOpen = false }
    Column {
        MessageRow(
            draft = draft,
            emotes = emotes.known,
            state = state,
            emotesOpen = emotesOpen,
            onTyping = { emotesOpen = false },
            onToggleEmotes = {
                emotesOpen = !emotesOpen
                focus.clearFocus()
                if (emotesOpen) panel.opened()
            },
            onSend = { viewModel.send(draft.text.toString()) { draft.clearText() } },
        )
        if (emotesOpen) {
            TwitchEmotePanel(
                state = emotes,
                onSearch = panel::search,
                onPick = { emote -> if (draft.add(emote)) panel.picked(emote) },
            )
        }
    }
}

private fun TextFieldState.add(emote: ChatEmote): Boolean {
    val added = TwitchEmoteGroups.insert(text.toString(), selection.min, selection.max, emote.name) ?: return false
    edit {
        replace(0, length, added.text)
        selection = TextRange(added.caret)
    }
    return true
}

@Composable
internal fun MessageRow(
    draft: TextFieldState,
    emotes: Map<String, ChatEmote>,
    state: ChatComposerState,
    emotesOpen: Boolean,
    onTyping: () -> Unit,
    onToggleEmotes: () -> Unit,
    onSend: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .background(colors.surfaceContainerHigh, CircleShape)
                .padding(start = Space.lg, end = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TwitchMessageField(
                draft = draft,
                emotes = emotes,
                enabled = !state.sending,
                onSend = onSend,
                modifier = Modifier.weight(1f).padding(vertical = Space.md).onFocusChanged { if (it.isFocused) onTyping() },
            )
            IconButton(onClick = onToggleEmotes) {
                Icon(
                    imageVector = Icons.Outlined.EmojiEmotions,
                    contentDescription = stringResource(if (emotesOpen) R.string.live_emotes_close else R.string.live_emotes_open),
                    tint = if (emotesOpen) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
        FilledIconButton(onClick = onSend, enabled = !state.sending && draft.text.isNotBlank(), modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.live_chat_send))
        }
    }
    if (state.failed) {
        Text(
            text = stringResource(R.string.live_chat_send_failed),
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
            modifier = Modifier
                .padding(start = Space.xl, end = Space.md, bottom = Space.sm)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
