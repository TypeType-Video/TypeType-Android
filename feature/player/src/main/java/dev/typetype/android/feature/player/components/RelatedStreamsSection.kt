package dev.typetype.android.feature.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import dev.typetype.android.core.ui.components.TypeTypeSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope

@Composable
fun RelatedStreamsSection(
    videos: List<Video>,
    onPlayVideo: (videoUrl: String) -> Unit,
    menuScope: VideoMenuScope,
    onOpenChannel: (channelUrl: String) -> Unit,
    autoplayEnabled: Boolean,
    onAutoplayChange: (Boolean) -> Unit,
    playsNext: Boolean,
    modifier: Modifier = Modifier,
) {
    val visibleVideos = videos.filterNot { menuScope.isHidden(it) }
    menuScope.TrackProgress(visibleVideos)
    if (visibleVideos.isEmpty()) return
    var visibleCount by remember(videos) { mutableIntStateOf(INITIAL_RELATED_VIDEO_COUNT) }
    val view = LocalView.current
    var loaderNearViewport by remember(videos) { mutableStateOf(false) }
    val videosToRender = visibleVideos.take(visibleCount)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        // Wraps in very large text: the title keeps one line and the switch goes under it.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(if (playsNext) R.string.player_up_next else R.string.player_more_videos),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            // One target for the words and the switch: TalkBack reads its name and state, and the whole row answers.
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .toggleable(value = autoplayEnabled, role = Role.Switch, onValueChange = onAutoplayChange)
                    .heightIn(min = 48.dp)
                    .padding(start = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.player_autoplay_short),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = Space.sm),
                )
                TypeTypeSwitch(checked = autoplayEnabled, onCheckedChange = null)
            }
        }
        videosToRender.forEach { video ->
            VideoCard(
                video = video,
                format = VideoCardFormat.Row,
                menuItemState = menuScope.stateFor(video),
                onMenuAction = { action -> menuScope.onAction(action, video) },
                onClick = { onPlayVideo(video.url) },
                onChannelClick = { onOpenChannel(video.uploaderUrl) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (visibleVideos.size > visibleCount) {
            LaunchedEffect(loaderNearViewport, visibleCount) {
                if (loaderNearViewport && visibleVideos.size > visibleCount) {
                    visibleCount = (visibleCount + RELATED_VIDEO_PAGE_SIZE)
                        .coerceAtMost(visibleVideos.size)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .onGloballyPositioned { layoutCoordinates ->
                        loaderNearViewport = layoutCoordinates.positionInRoot().y <=
                            view.height + RELATED_AUTO_LOAD_MARGIN_PX
                    },
            )
        }
    }
}

private const val INITIAL_RELATED_VIDEO_COUNT = 6
private const val RELATED_VIDEO_PAGE_SIZE = 12
private const val RELATED_AUTO_LOAD_MARGIN_PX = 420f
