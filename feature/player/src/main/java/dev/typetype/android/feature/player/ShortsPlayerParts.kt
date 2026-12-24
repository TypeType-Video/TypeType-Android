package dev.typetype.android.feature.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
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
