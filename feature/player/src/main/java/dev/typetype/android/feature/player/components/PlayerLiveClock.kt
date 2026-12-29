package dev.typetype.android.feature.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.util.Formats
import dev.typetype.android.core.ui.theme.Space

val LocalLivePlayback = staticCompositionLocalOf { false }

private const val LIVE_EDGE_MS = 20_000L

// A live has no length worth reading: it says whether this is the live moment or how far behind, and a tap returns to it.
@Composable
internal fun PlayerLiveClock(
    player: Player,
    positionMs: Long,
    durationMs: Long,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val behindMs = (durationMs - positionMs).coerceAtLeast(0L)
    val atEdge = behindMs < LIVE_EDGE_MS
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                enabled = !atEdge,
                role = Role.Button,
                onClickLabel = stringResource(R.string.player_back_to_live),
                onClick = { player.seekToDefaultPosition() },
            )
            .heightIn(min = 40.dp)
            .padding(end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(if (atEdge) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f), CircleShape),
        )
        Text(
            text = if (atEdge) stringResource(R.string.player_live_edge) else "\u2212" + Formats.durationOfMillis(behindMs),
            style = style,
            color = Color.White,
            maxLines = 1,
        )
    }
}
