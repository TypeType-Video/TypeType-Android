package dev.typetype.android.feature.player.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.feature.player.AutoplayCountdownState

// The end of a video: the next one waits as a small sharp picture, and its play button fills as the time runs out.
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
    val image = buildImageUrl(serverBaseUrl, branding.thumbnailUrl)
    BoxWithConstraints(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        // On the page the video is short: in large text the title gives its second line and the channel their place.
        val roomy = maxHeight >= ROOMY_HEIGHT
        val tight = !roomy && LocalDensity.current.fontScale > LARGE_TEXT
        // A thumbnail stretched over a whole screen is only blur and blocks: it is the light behind, never the picture.
        // Before Android 12 nothing can blur it, so the screen stays black there.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(BACKDROP_BLUR).alpha(BACKDROP_STRENGTH),
            )
        }
        Row(
            modifier = Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = Space.edge),
            horizontalArrangement = Arrangement.spacedBy(if (roomy) Space.xl else Space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NextPicture(
                image = image,
                state = state,
                ring = if (roomy) RING_ROOMY else RING,
                modifier = Modifier.weight(PICTURE_WEIGHT),
            )
            Column(modifier = Modifier.weight(TEXT_WEIGHT), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(
                    text = pluralStringResource(
                        R.plurals.player_autoplay_up_next,
                        state.remainingSeconds,
                        state.remainingSeconds,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = branding.title,
                    style = if (roomy) MaterialTheme.typography.contentTitle else MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = if (tight) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.target.channelName.isNotBlank() && !tight) {
                    Text(
                        text = state.target.channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.padding(top = if (roomy) Space.sm else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = state.cancel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(text = stringResource(R.string.player_autoplay_stay), maxLines = 1)
                    }
                    IconButton(onClick = state.togglePause) {
                        Icon(
                            // Not a play arrow: the one on the picture starts the video, this one only restarts the clock.
                            imageVector = if (state.paused) Icons.Filled.Timer else Icons.Filled.Pause,
                            contentDescription = stringResource(
                                if (state.paused) R.string.player_autoplay_resume else R.string.player_autoplay_pause,
                            ),
                            tint = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

// The whole picture plays the next video now; the ring around its button is the time left.
@Composable
private fun NextPicture(image: String, state: AutoplayCountdownState, ring: Dp, modifier: Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(PICTURE_ASPECT)
            .clip(RoundedCornerShape(Radius.image))
            .clickable(
                onClickLabel = stringResource(R.string.player_autoplay_play_now),
                role = Role.Button,
                onClick = state.playNow,
            )
            .semantics { contentDescription = state.target.title },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier.size(ring).background(Color.Black.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                progress = { 1f - state.progress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                strokeWidth = RING_STROKE,
                gapSize = 0.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(ring / 2),
            )
        }
    }
}

private val ROOMY_HEIGHT = 300.dp
private val MAX_WIDTH = 720.dp
private val RING = 44.dp
private val RING_ROOMY = 64.dp
private val RING_STROKE = 3.dp
private val BACKDROP_BLUR = 40.dp
private const val BACKDROP_STRENGTH = 0.35f
private const val PICTURE_WEIGHT = 0.42f
private const val TEXT_WEIGHT = 0.58f
private const val PICTURE_ASPECT = 16f / 9f
private const val LARGE_TEXT = 1.3f
