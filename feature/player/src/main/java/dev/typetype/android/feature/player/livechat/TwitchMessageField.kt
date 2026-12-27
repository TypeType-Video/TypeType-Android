package dev.typetype.android.feature.player.livechat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.twitch.EmoteDraft
import dev.typetype.android.domain.twitch.TwitchEmoteGroups
import kotlin.math.roundToInt

/** The message being written, its emotes as images. The state keeps their words, which is what is sent. */
@Composable
internal fun TwitchMessageField(
    draft: TextFieldState,
    emotes: Map<String, ChatEmote>,
    enabled: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<(() -> TextLayoutResult?)?>(null) }
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        state = draft,
        // TalkBack reads what is displayed, where an emote is only a blank.
        modifier = modifier.semantics {
            if (EmoteDraft.words(draft.text, emotes).isNotEmpty()) stateDescription = draft.text.toString().trim()
        },
        enabled = enabled,
        inputTransformation = remember(emotes) { InputTransformation.maxLength(TwitchEmoteGroups.MAX_MESSAGE).then(EraseWholeEmotes(emotes)) },
        outputTransformation = remember(emotes) { EmoteRoom(emotes) },
        textStyle = style.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        onKeyboardAction = { onSend() },
        onTextLayout = { layout = it },
        scrollState = scroll,
        decorator = { field ->
            Box(Modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.CenterStart) {
                if (draft.text.isEmpty()) {
                    Text(stringResource(R.string.live_chat_send_hint), style = style, color = colors.onSurfaceVariant, maxLines = 1)
                }
                Box {
                    field()
                    DraftEmotes(draft, emotes, layout, scroll::value)
                }
            }
        },
    )
}

@Composable
private fun DraftEmotes(
    draft: TextFieldState,
    emotes: Map<String, ChatEmote>,
    layout: (() -> TextLayoutResult?)?,
    scrolled: () -> Int,
) {
    val density = LocalDensity.current
    var shift = 0
    EmoteDraft.words(draft.text, emotes).forEach { word ->
        val room = word.start + shift
        shift += ROOM.length - (word.end - word.start)
        AsyncImage(
            model = buildImageUrl(LocalServerBaseUrl.current, word.emote.url),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .absoluteOffset {
                    val text = layout?.invoke()
                    val size = with(density) { DRAFT_EMOTE.toPx() }
                    // The words and their layout do not always change in the same frame.
                    if (text == null || room + ROOM.length > text.layoutInput.text.length) return@absoluteOffset OUT_OF_SIGHT
                    val first = text.getBoundingBox(room)
                    val last = text.getBoundingBox(room + ROOM.length - 1)
                    IntOffset(
                        ((first.left + last.right - size) / 2 - scrolled()).roundToInt(),
                        ((first.top + first.bottom - size) / 2).roundToInt(),
                    )
                }
                .size(DRAFT_EMOTE),
        )
    }
}

/** Keeps, in place of each emote, the blank its image is laid on. */
private class EmoteRoom(private val emotes: Map<String, ChatEmote>) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        EmoteDraft.words(asCharSequence().toString(), emotes).asReversed().forEach { replace(it.start, it.end, ROOM) }
    }
}

private class EraseWholeEmotes(private val emotes: Map<String, ChatEmote>) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val left = EmoteDraft.eraseWhole(originalText, asCharSequence(), emotes) ?: return
        replace(0, length, left.text)
        placeCursorBeforeCharAt(left.caret)
    }
}

// Two em spaces: as wide as two letters are high, whatever the font.
private const val ROOM = "\u2003\u2003"
private val DRAFT_EMOTE = 24.dp
private val OUT_OF_SIGHT = IntOffset(-10_000, 0)
