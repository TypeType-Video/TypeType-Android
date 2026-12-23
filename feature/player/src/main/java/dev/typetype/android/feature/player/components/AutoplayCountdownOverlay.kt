package dev.typetype.android.feature.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.feature.player.AutoplayCountdownState

// The end of a video: the next one shows itself, and the two answers are two real buttons, play it or stay.
@Composable
internal fun AutoplayCountdownOverlay(
    state: AutoplayCountdownState,
    modifier: Modifier = Modifier,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    val branding = rememberVideoBranding(
        sourceUrl = state.target.videoUrl,
        title = state.target.title,
        thumbnailUrl = state.target.thumbnailUrl,
        durationSeconds = 0,
    )
    BoxWithConstraints(modifier = modifier.background(Color.Black)) {
        // On the page the video is short: in large text the title gives its second line and the channel their place.
        val roomy = maxHeight >= ROOMY_HEIGHT
        val tight = !roomy && LocalDensity.current.fontScale > LARGE_TEXT
        AsyncImage(
            model = buildImageUrl(serverBaseUrl, branding.thumbnailUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.82f))),
            ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = Space.edge, vertical = Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Text(
                text = pluralStringResource(
                    R.plurals.player_autoplay_up_next,
                    state.remainingSeconds,
                    state.remainingSeconds,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = branding.title,
                style = if (roomy) MaterialTheme.typography.contentTitle else MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = if (tight) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.target.channelName.isNotBlank() && !tight) {
                Text(
                    text = state.target.channelName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.padding(top = Space.xs),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = state.playNow) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.player_autoplay_play_now),
                        maxLines = 1,
                        modifier = Modifier.padding(start = Space.xs),
                    )
                }
                Button(
                    onClick = state.cancel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White,
                    ),
                ) {
                    Text(text = stringResource(R.string.player_autoplay_stay), maxLines = 1)
                }
                IconButton(onClick = state.togglePause) {
                    Icon(
                        imageVector = if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(
                            if (state.paused) R.string.player_autoplay_resume else R.string.player_autoplay_pause,
                        ),
                        tint = Color.White,
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { state.progress },
            trackColor = Color.White.copy(alpha = 0.2f),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        )
    }
}

private val ROOMY_HEIGHT = 300.dp
private const val LARGE_TEXT = 1.3f
