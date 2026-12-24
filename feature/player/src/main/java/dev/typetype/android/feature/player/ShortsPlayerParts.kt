package dev.typetype.android.feature.player

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.OnVideoDisc

@Composable
internal fun ShortsPlaybackOptionsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = OnVideoDisc, contentColor = Color.White),
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.player_playback_options),
        )
    }
}

@Composable
internal fun ShortsEndedEffect(player: Player?, onAdvance: () -> Unit) {
    val currentOnAdvance by rememberUpdatedState(onAdvance)
    DisposableEffect(player) {
        var advancedMediaId: String? = null
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState != Player.STATE_ENDED) return
                val mediaId = player?.currentMediaItem?.mediaId ?: return
                if (mediaId == advancedMediaId) return
                advancedMediaId = mediaId
                currentOnAdvance()
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
}

/** Loading is said by a thin line at the foot of the picture, where the playback line will be. */
@Composable
internal fun ShortsLoadingLine(modifier: Modifier = Modifier) {
    val strip = WindowInsets.mandatorySystemGestures.asPaddingValues().calculateBottomPadding()
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().padding(bottom = strip).height(2.dp),
        color = Color.White,
        trackColor = Color.White.copy(alpha = 0.2f),
    )
}
