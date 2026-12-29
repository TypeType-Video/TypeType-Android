package dev.typetype.android.feature.player.components

import dev.typetype.android.core.ui.theme.Motion
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.UnpluggedTv
import dev.typetype.android.core.ui.theme.Radius
import dev.typetype.android.core.ui.theme.Space

val LocalPlayerOffline = staticCompositionLocalOf { false }

private val NoticeBackdrop = Color(0xFF050506)

@Composable
internal fun PlayerBufferingIndicator(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val offline = LocalPlayerOffline.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(Motion.fade()),
        exit = fadeOut(Motion.fade()),
        modifier = modifier,
    ) {
        // Without a connection the player waits for it by itself: a ring that never ends would say nothing.
        if (offline) OfflineNotice() else CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun OfflineNotice() {
    Column(
        modifier = Modifier
            .background(NoticeBackdrop.copy(alpha = 0.72f), RoundedCornerShape(Radius.card))
            .padding(horizontal = Space.xl, vertical = Space.md)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        UnpluggedTv(hole = NoticeBackdrop, modifier = Modifier.size(56.dp))
        Text(
            text = stringResource(R.string.player_offline_title),
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
        Text(
            text = stringResource(R.string.player_offline_message),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
    }
}
