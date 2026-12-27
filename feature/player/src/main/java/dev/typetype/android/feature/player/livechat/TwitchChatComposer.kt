package dev.typetype.android.feature.player.livechat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.windowHeightDp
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
    var draft by rememberSaveable(videoUrl, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var emotesOpen by rememberSaveable(videoUrl) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    BackHandler(enabled = emotesOpen) { emotesOpen = false }
    Column {
        MessageRow(
            draft = draft,
            state = state,
            emotesOpen = emotesOpen,
            onDraftChange = { if (it.text.length <= TwitchEmoteGroups.MAX_MESSAGE) draft = it },
            onTyping = { emotesOpen = false },
            onToggleEmotes = {
                emotesOpen = !emotesOpen
                if (emotesOpen) focus.clearFocus()
            },
            onSend = { viewModel.send(draft.text) { draft = TextFieldValue() } },
        )
        if (emotesOpen) {
            val login = (TwitchUrls.parse(videoUrl) as? TwitchTarget.Live)?.login.orEmpty()
            val panel: TwitchEmotePanelViewModel = hiltViewModel(key = "chat-emotes")
            val emotes by panel.state.collectAsStateWithLifecycle()
            LaunchedEffect(panel, login, assets) { panel.open(login, assets.emotes) }
            TwitchEmotePanel(
                state = emotes,
                onPick = { emote ->
                    TwitchEmoteGroups.insert(draft.text, draft.selection.min, draft.selection.max, emote.name)?.let {
                        draft = TextFieldValue(it.text, TextRange(it.caret))
                        panel.picked(emote)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(minOf(PANEL_HEIGHT, (windowHeightDp() * PANEL_SHARE).dp)),
            )
        }
    }
}

@Composable
private fun MessageRow(
    draft: TextFieldValue,
    state: ChatComposerState,
    emotesOpen: Boolean,
    onDraftChange: (TextFieldValue) -> Unit,
    onTyping: () -> Unit,
    onToggleEmotes: () -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        val field = MaterialTheme.colorScheme.surfaceContainerHigh
        TextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.weight(1f).onFocusChanged { if (it.isFocused) onTyping() },
            singleLine = true,
            enabled = !state.sending,
            isError = state.failed,
            shape = CircleShape,
            placeholder = { Text(stringResource(R.string.live_chat_send_hint)) },
            trailingIcon = {
                IconButton(onClick = onToggleEmotes) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = stringResource(if (emotesOpen) R.string.live_emotes_close else R.string.live_emotes_open),
                        tint = if (emotesOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            supportingText = if (state.failed) ({ Text(stringResource(R.string.live_chat_send_failed)) }) else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = field,
                unfocusedContainerColor = field,
                disabledContainerColor = field,
                errorContainerColor = field,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
        )
        FilledIconButton(onClick = onSend, enabled = !state.sending && draft.text.isNotBlank(), modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.live_chat_send))
        }
    }
}

private val PANEL_HEIGHT = 312.dp
private const val PANEL_SHARE = 0.42f
