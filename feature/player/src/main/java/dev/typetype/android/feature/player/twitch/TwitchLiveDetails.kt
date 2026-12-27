package dev.typetype.android.feature.player.twitch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.domain.stream.Stream
import kotlinx.coroutines.delay

// One line between a Twitch live and its chat: who streams, what, for how many and since when. The title is on the
// video already, and all the rest of the screen is for the chat.
@Composable
internal fun TwitchLiveDetails(stream: Stream, login: String, onOpenChannel: (String) -> Unit, modifier: Modifier) {
    val viewModel: TwitchLiveDetailsViewModel = hiltViewModel(key = "twitch-live-details")
    LaunchedEffect(login) { viewModel.start(login) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val info = state.channel?.liveInfo
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(CLOCK_TICK_MS)
            value = System.currentTimeMillis()
        }
    }
    TwitchLiveLine(
        name = state.channel?.displayName ?: stream.uploaderName,
        avatarUrl = state.channel?.avatarUrl ?: stream.uploaderAvatarUrl,
        category = info?.category,
        viewers = info?.viewers ?: stream.viewCount,
        uptime = uptime(info?.startedAtMillis ?: stream.uploadedAtMillis, now),
        following = state.following.takeIf { state.followable },
        onOpenChannel = { onOpenChannel(stream.uploaderUrl) },
        onToggleFollow = viewModel::toggleFollow,
        modifier = modifier,
    )
}

/** [following] is null for someone who cannot follow: no Twitch account is linked. */
@Composable
internal fun TwitchLiveLine(
    name: String,
    avatarUrl: String,
    category: String?,
    viewers: Long,
    uptime: String?,
    following: Boolean?,
    onOpenChannel: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Row(
            modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpenChannel).padding(vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            ProfileAvatar(
                imageUrl = avatarUrl,
                fallbackLetter = name.take(1),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
            )
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val count = Formats.count(viewers)
                val spoken = listOfNotNull(
                    category,
                    stringResource(R.string.video_watching_short, count),
                    uptime?.let { stringResource(R.string.twitch_live_for, it) },
                ).joinToString(", ")
                Text(
                    text = listOfNotNull(category, count, uptime).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { contentDescription = spoken },
                )
            }
        }
        when (following) {
            true -> FilledTonalButton(onClick = onToggleFollow) { Text(stringResource(R.string.twitch_channel_following)) }
            false -> Button(
                onClick = onToggleFollow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                ),
            ) { Text(stringResource(R.string.twitch_channel_follow)) }
            null -> Unit
        }
    }
}

@Composable
private fun uptime(startedAtMillis: Long, now: Long): String? {
    if (startedAtMillis <= 0) return null
    val minutes = ((now - startedAtMillis) / 60_000).coerceAtLeast(0).toInt()
    if (minutes < 60) return stringResource(R.string.twitch_live_uptime_minutes, minutes)
    return stringResource(R.string.twitch_live_uptime_hours, minutes / 60, minutes % 60)
}

private const val CLOCK_TICK_MS = 30_000L
