package dev.typetype.android.feature.subscriptions

import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.typetype.android.R
import dev.typetype.android.domain.feed.Video
import kotlinx.coroutines.launch

// Newer videos join the feed above what the user reads, without moving it: the pill says so and leads to them.
@Composable
internal fun NewVideosAbove(gridState: LazyGridState, videos: List<Video>) {
    var leaderId by rememberSaveable { mutableStateOf(videos.firstOrNull()?.id) }
    val atTop by remember { derivedStateOf { !gridState.canScrollBackward } }
    LaunchedEffect(atTop, videos) { if (atTop) leaderId = videos.firstOrNull()?.id }
    val count = if (atTop) 0 else newVideosAbove(videos, leaderId)
    val scope = rememberCoroutineScope()
    NewVideosPill(count) { scope.launch { gridState.animateScrollToItem(0) } }
}

@Composable
private fun NewVideosPill(count: Int, onClick: () -> Unit) {
    // The number stays the same while the pill leaves.
    var shown by remember { mutableStateOf(count) }
    if (count > 0) shown = count
    Box(Modifier.fillMaxWidth().zIndex(1f), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = count > 0,
            enter = fadeIn(Motion.fade()) + slideInVertically { -it },
            exit = fadeOut(Motion.fade()) + slideOutVertically { -it },
        ) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(top = Space.sm)
                    .height(40.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(
                    modifier = Modifier.padding(start = Space.md, end = Space.lg),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        pluralStringResource(R.plurals.subscriptions_new_videos, shown, shown),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
