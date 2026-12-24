package dev.typetype.android.feature.home

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import dev.typetype.android.core.ui.components.bleed
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.HistoryItem

/** A video left unfinished, whether the history of the phone or the recommender names it. */
internal data class ResumeEntry(val video: Video, val progressFraction: Float, val key: String = video.url)

internal fun HistoryItem.asResumeEntry() = ResumeEntry(
    video = asVideo(),
    progressFraction = if (durationSeconds > 0L) (progressSeconds / durationSeconds.toFloat()).coerceIn(0f, 1f) else 0f,
    key = id,
)

/** The videos left unfinished, the last one first. One fills the row; with several, the next one shows at the edge. */
@Composable
internal fun HomeResume(
    entries: List<ResumeEntry>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val width = if (entries.size == 1) 1f else PEEKING_WIDTH
    LazyRow(
        modifier = modifier.bleed(Space.edge),
        state = listState,
        contentPadding = PaddingValues(horizontal = Space.edge),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        flingBehavior = rememberSnapFlingBehavior(listState),
    ) {
        items(entries, key = { "continue-${it.key}" }, contentType = { "resume" }) { entry ->
            ResumeItem(entry, menuScope, onPlayVideo, Modifier.fillParentMaxWidth(width))
        }
    }
}

@Composable
private fun ResumeItem(
    entry: ResumeEntry,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    modifier: Modifier,
) {
    val video = entry.video
    val branding = rememberVideoBranding(
        sourceUrl = video.url,
        title = video.title,
        thumbnailUrl = video.thumbnailUrl,
        durationSeconds = video.durationSeconds,
    )
    var menuVisible by remember { mutableStateOf(false) }
    ResumeCard(
        title = branding.title,
        channel = video.uploaderName,
        thumbnailUrl = branding.thumbnailUrl,
        remaining = remainingLabel(video.durationSeconds, entry.progressFraction),
        progressFraction = entry.progressFraction,
        onClick = { onPlayVideo(video.url) },
        onLongClick = { menuVisible = true },
        modifier = modifier,
    )
    if (menuVisible) {
        VideoCardMenu(
            onAction = { action -> menuScope.onAction(action, video) },
            onDismiss = { menuVisible = false },
            state = menuScope.stateFor(video, listedIn = HiddenPlace.Continue),
            showOpenChannel = video.uploaderUrl.isNotBlank(),
            title = video.title,
            channel = video.uploaderName,
        )
    }
}

@Composable
private fun remainingLabel(durationSeconds: Long, progressFraction: Float): String {
    val left = (durationSeconds * (1f - progressFraction)).toLong()
    return when {
        durationSeconds <= 0L || progressFraction <= 0f -> stringResource(R.string.home_resume)
        left < SECONDS_PER_MINUTE -> stringResource(R.string.home_resume_almost_done)
        left < SECONDS_PER_HOUR -> stringResource(R.string.home_resume_minutes, (left / SECONDS_PER_MINUTE).toInt())
        else -> stringResource(
            R.string.home_resume_hours,
            (left / SECONDS_PER_HOUR).toInt(),
            (left % SECONDS_PER_HOUR / SECONDS_PER_MINUTE).toInt(),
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

private const val PEEKING_WIDTH = 0.9f
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3600L
