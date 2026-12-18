package dev.typetype.android.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.core.ui.components.SectionHeader
import dev.typetype.android.core.ui.components.VideoCardMenu
import dev.typetype.android.core.ui.components.VideoDurationBadge
import dev.typetype.android.core.ui.components.SkeletonImage
import dev.typetype.android.core.ui.components.VideoMoreActionsButton
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem
import dev.typetype.android.feature.menu.VideoMenuScope

@Composable
internal fun ContinueWatchingSection(
    items: List<HistoryItem>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val serverBaseUrl = LocalServerBaseUrl.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(
            text = stringResource(R.string.home_section_continue_watching),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(
                items = items,
                key = { "continue-${it.id}" },
                contentType = { "continue-watching-video" },
            ) { item ->
                ContinueWatchingCard(
                    item = item,
                    serverBaseUrl = serverBaseUrl,
                    menuScope = menuScope,
                    onClick = { onPlayVideo(item.url) },
                    onOpenChannel = onOpenChannel,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinueWatchingCard(
    item: HistoryItem,
    serverBaseUrl: String?,
    menuScope: VideoMenuScope,
    onClick: () -> Unit,
    onOpenChannel: (String) -> Unit,
) {
    val branding = rememberVideoBranding(
        sourceUrl = item.url,
        title = item.title,
        thumbnailUrl = item.thumbnailUrl,
        durationSeconds = item.durationSeconds,
    )
    var menuVisible by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(224.dp)
            .combinedClickable(onClick = onClick, onLongClick = { menuVisible = true }, role = Role.Button),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            SkeletonImage(
                imageUrl = branding.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
            VideoDurationBadge(
                durationSeconds = item.durationSeconds,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
            )
            WatchProgressBar(
                progressSeconds = item.progressSeconds,
                durationSeconds = item.durationSeconds,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = branding.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            VideoMoreActionsButton(onClick = { menuVisible = true })
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.channelAvatarUrl.isNotBlank()) {
                AsyncImage(
                    model = buildImageUrl(serverBaseUrl, item.channelAvatarUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .then(
                            if (item.channelUrl.isNotBlank()) {
                                Modifier.clickable(role = Role.Button) {
                                    onOpenChannel(item.channelUrl)
                                }
                            } else {
                                Modifier
                            },
                        ),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = item.channelName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (item.channelUrl.isNotBlank()) {
                    Modifier.clickable(role = Role.Button) { onOpenChannel(item.channelUrl) }
                } else {
                    Modifier
                },
            )
        }
    }
    if (menuVisible) {
        val video = remember(item) { item.asVideo() }
        VideoCardMenu(
            onAction = { action -> menuScope.onAction(action, video) },
            onDismiss = { menuVisible = false },
            state = menuScope.stateFor(video, listedIn = HiddenPlace.Continue),
            showOpenChannel = item.channelUrl.isNotBlank(),
        )
    }
}

@Composable
private fun WatchProgressBar(
    progressSeconds: Long,
    durationSeconds: Long,
    modifier: Modifier = Modifier,
) {
    val fraction = if (durationSeconds > 0L) {
        progressSeconds / durationSeconds.toFloat()
    } else {
        0f
    }.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

private fun HistoryItem.asVideo() = Video(
    id = id,
    url = url,
    title = title,
    thumbnailUrl = thumbnailUrl,
    uploaderName = channelName,
    uploaderUrl = channelUrl,
    uploaderAvatarUrl = channelAvatarUrl,
    uploaderVerified = false,
    durationSeconds = durationSeconds,
    isLive = false,
    viewCount = 0L,
    uploadedAtMillis = 0L,
    isShortFormContent = false,
    shortDescription = null,
)
