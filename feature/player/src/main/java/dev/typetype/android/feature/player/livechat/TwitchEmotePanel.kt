package dev.typetype.android.feature.player.livechat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.livechat.ChatEmote
import dev.typetype.android.domain.twitch.EmoteTab

/** The emotes in the place of the keyboard: the recent ones first, then those of the channel, then each service. */
@Composable
internal fun TwitchEmotePanel(state: EmotePanelState, onPick: (ChatEmote) -> Unit, modifier: Modifier = Modifier) {
    var chosen by rememberSaveable { mutableStateOf<EmoteTab?>(null) }
    val tab = chosen?.takeIf { it in state.tabs } ?: state.tabs.keys.firstOrNull()
    Column(
        modifier
            .clip(RoundedCornerShape(topStart = PANEL_CORNER, topEnd = PANEL_CORNER))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        if (tab == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.loading) {
                    CircularProgressIndicator()
                } else {
                    Text(stringResource(R.string.live_emotes_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return@Column
        }
        EmoteTabs(state.tabs.keys.toList(), tab) { chosen = it }
        key(tab) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(EMOTE_CELL),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Space.md, end = Space.md, bottom = Space.md),
            ) {
                if (tab == EmoteTab.Recent) {
                    emoteSection(R.string.live_emotes_recent, state.tabs.getValue(tab), onPick)
                    state.tabs[EmoteTab.Channel]?.let { emoteSection(R.string.live_emotes_from_channel, it, onPick) }
                } else {
                    emotes(state.tabs.getValue(tab), "tab", onPick)
                }
            }
        }
    }
}

@Composable
private fun EmoteTabs(tabs: List<EmoteTab>, selected: EmoteTab, onSelect: (EmoteTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Space.sm, vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        tabs.forEach { tab ->
            val colors = MaterialTheme.colorScheme
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (tab == selected) colors.surfaceContainerHighest else colors.surfaceContainer)
                    .selectable(selected = tab == selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .heightIn(min = 48.dp)
                    .padding(horizontal = Space.md),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tab.label(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (tab == selected) colors.onSurface else colors.onSurfaceVariant,
                )
            }
        }
    }
}

private fun LazyGridScope.emoteSection(title: Int, list: List<ChatEmote>, onPick: (ChatEmote) -> Unit) {
    item(key = "title-$title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Space.xs, top = Space.sm, bottom = Space.xs).semantics { heading() },
        )
    }
    emotes(list, "$title", onPick)
}

private fun LazyGridScope.emotes(list: List<ChatEmote>, section: String, onPick: (ChatEmote) -> Unit) {
    items(list, key = { "$section-${it.name}" }, contentType = { "emote" }) { emote ->
        Box(
            modifier = Modifier
                .size(EMOTE_CELL)
                .clip(RoundedCornerShape(EMOTE_CORNER))
                .clickable(role = Role.Button) { onPick(emote) }
                .semantics { contentDescription = emote.name },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = buildImageUrl(LocalServerBaseUrl.current, emote.url),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(EMOTE_IMAGE),
            )
        }
    }
}

@Composable
private fun EmoteTab.label(): String = when (this) {
    EmoteTab.Recent -> stringResource(R.string.live_emotes_recent)
    EmoteTab.Channel -> stringResource(R.string.live_emotes_channel)
    EmoteTab.Twitch -> "Twitch"
    EmoteTab.SevenTv -> "7TV"
    EmoteTab.BetterTtv -> "BTTV"
    EmoteTab.FrankerFaceZ -> "FFZ"
}

private val PANEL_CORNER = 20.dp
private val EMOTE_CORNER = 10.dp
private val EMOTE_CELL = 48.dp
private val EMOTE_IMAGE = 32.dp
