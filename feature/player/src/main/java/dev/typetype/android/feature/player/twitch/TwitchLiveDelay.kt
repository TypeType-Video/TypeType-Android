@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package dev.typetype.android.feature.player.twitch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.feature.player.components.rememberActiveVideoFormat
import java.util.Locale
import kotlinx.coroutines.delay

/** What the player measures of a live; what it cannot tell is null and is not shown. */
internal data class LiveMeasures(val delayMs: Long?, val bufferMs: Long)

internal fun Player.liveMeasures() = LiveMeasures(
    delayMs = currentLiveOffset.takeIf { it != C.TIME_UNSET && it >= 0 },
    bufferMs = totalBufferedDuration.coerceAtLeast(0),
)

@Composable
private fun rememberLiveMeasures(player: Player): LiveMeasures {
    val measures by produceState(player.liveMeasures(), player) {
        while (true) {
            value = player.liveMeasures()
            delay(MEASURE_MS)
        }
    }
    return measures
}

/** How far behind the live the picture is; a touch opens the rest of what the player knows. */
@Composable
internal fun LiveDelayPill(player: Player, chrome: TwitchPlayerChrome, modifier: Modifier = Modifier) {
    val delayMs = rememberLiveMeasures(player).delayMs ?: return
    val value = oneDecimal(delayMs / 1_000f)
    val label = stringResource(R.string.live_delay_description, value)
    val action = stringResource(if (chrome.statsOpen) R.string.live_stats_hide else R.string.live_stats_show)
    val toggle = { chrome.statsOpen = !chrome.statsOpen }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = action, onClick = toggle)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick(action) { toggle(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.clip(CircleShape).background(PANEL).padding(horizontal = Space.md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            Text(
                text = stringResource(R.string.live_delay_seconds, value),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun LiveStatsPanel(player: Player, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val measures = rememberLiveMeasures(player)
    val format = rememberActiveVideoFormat(player)
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Black.copy(alpha = 0.9f))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.live_stats_hide), onClick = onClose)
            .width(IntrinsicSize.Max)
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        measures.delayMs?.let { Stat(R.string.live_stats_delay, seconds(it)) }
        format?.let { Stat(R.string.live_stats_picture, it.qualityLabel) }
        format?.bitsPerSecond?.let {
            Stat(R.string.live_stats_bitrate, stringResource(R.string.live_stats_mbps, oneDecimal(it / 1_000_000f)))
        }
        Stat(R.string.live_stats_buffer, seconds(measures.bufferMs))
    }
}

@Composable
private fun Stat(label: Int, value: String) {
    val style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.xl, Alignment.End),
    ) {
        Text(stringResource(label), style = style, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
        Text(value, style = style.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1)
    }
}

@Composable
private fun seconds(ms: Long): String = stringResource(R.string.live_delay_seconds, oneDecimal(ms / 1_000f))

private fun oneDecimal(value: Float): String = String.format(Locale.getDefault(), "%.1f", value)

private val PANEL = Color.Black.copy(alpha = 0.72f)
private const val MEASURE_MS = 1_000L
