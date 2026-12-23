package dev.typetype.android.feature.home

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.core.ui.branding.rememberVideoBranding
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.core.ui.components.ResumeCard
import dev.typetype.android.core.ui.components.VideoCardMenu
import dev.typetype.android.feature.menu.VideoMenuScope
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem

/** The videos left unfinished, the last one first. One fills the row; with several, the next one shows at the edge. */
@Composable
internal fun HomeResume(
    items: List<HistoryItem>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val width = if (items.size == 1) 1f else PEEKING_WIDTH
    LazyRow(
        modifier = modifier,
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        flingBehavior = rememberSnapFlingBehavior(listState),
    ) {
        items(items, key = { "continue-${it.id}" }, contentType = { "resume" }) { item ->
            ResumeItem(item, menuScope, onPlayVideo, Modifier.fillParentMaxWidth(width))
        }
    }
}

@Composable
private fun ResumeItem(
    item: HistoryItem,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    modifier: Modifier,
) {
    val branding = rememberVideoBranding(
        sourceUrl = item.url,
        title = item.title,
        thumbnailUrl = item.thumbnailUrl,
        durationSeconds = item.durationSeconds,
    )
    var menuVisible by remember { mutableStateOf(false) }
    ResumeCard(
        title = branding.title,
        channel = item.channelName,
        thumbnailUrl = branding.thumbnailUrl,
        remaining = remainingLabel(item),
        progressFraction = item.progressFraction(),
        onClick = { onPlayVideo(item.url) },
        onLongClick = { menuVisible = true },
        modifier = modifier,
    )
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
private fun remainingLabel(item: HistoryItem): String {
    val left = item.durationSeconds - item.progressSeconds
    return when {
        item.durationSeconds <= 0L -> stringResource(R.string.home_resume)
        left < SECONDS_PER_MINUTE -> stringResource(R.string.home_resume_almost_done)
        left < SECONDS_PER_HOUR -> stringResource(R.string.home_resume_minutes, (left / SECONDS_PER_MINUTE).toInt())
        else -> stringResource(
            R.string.home_resume_hours,
            (left / SECONDS_PER_HOUR).toInt(),
            (left % SECONDS_PER_HOUR / SECONDS_PER_MINUTE).toInt(),
        )
    }
}

private fun HistoryItem.progressFraction(): Float =
    if (durationSeconds > 0L) (progressSeconds / durationSeconds.toFloat()).coerceIn(0f, 1f) else 0f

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

private const val PEEKING_WIDTH = 0.9f
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
