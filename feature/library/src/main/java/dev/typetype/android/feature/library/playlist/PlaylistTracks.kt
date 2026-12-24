package dev.typetype.android.feature.library.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.PlaylistVideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.domain.library.PlaylistVideo
import dev.typetype.android.domain.library.VideoMeta

/** One video of a playlist as a line. While the playlist is being reordered, its menu gives way to a handle. */
@Composable
internal fun LazyItemScope.PlaylistTrack(
    video: PlaylistVideo,
    isWatched: Boolean,
    meta: VideoMeta?,
    reorder: PlaylistReorderState?,
    reorderEnabled: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onStep: (direction: Int) -> Unit,
) {
    val carried = reorder?.draggingKey == video.id
    val lifted = MaterialTheme.shapes.small
    PlaylistVideoCard(
        video = video,
        onClick = { if (reorder == null) onOpen() },
        onLongPress = { if (reorder == null) onMenu() },
        isWatched = isWatched,
        format = VideoCardFormat.Row,
        meta = meta,
        onChannelClick = onOpenChannel.takeIf { reorder == null },
        onMoreClick = onMenu,
        trailing = reorder?.let { state -> { ReorderHandle(video, state, reorderEnabled, onStep) } },
        modifier = if (carried) {
            Modifier
                .zIndex(1f)
                .graphicsLayer {
                    translationY = reorder?.offset ?: 0f
                    shadowElevation = LIFT.toPx()
                    shape = lifted
                    clip = true
                }
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        } else {
            Modifier.animateItem()
        },
    )
}

@Composable
private fun ReorderHandle(video: PlaylistVideo, state: PlaylistReorderState, enabled: Boolean, onStep: (Int) -> Unit) {
    val label = stringResource(R.string.playlist_reorder_handle, video.title)
    val up = stringResource(R.string.playlist_action_move_up)
    val down = stringResource(R.string.playlist_action_move_down)
    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(video.id, enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { state.start(video.id) },
                    onDrag = { change, amount ->
                        change.consume()
                        state.drag(amount.y)
                    },
                    onDragEnd = state::end,
                    onDragCancel = state::end,
                )
            }
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(up) {
                        onStep(-1)
                        true
                    },
                    CustomAccessibilityAction(down) {
                        onStep(1)
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val LIFT = 6.dp
