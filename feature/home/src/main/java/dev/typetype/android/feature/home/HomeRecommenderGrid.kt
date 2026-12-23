package dev.typetype.android.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.core.ui.components.VideoCardFormat
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope

/** One shelf for each reason the recommender gives. The first is the widest: it is the one that matters today. */
internal fun LazyGridScope.recommendedRows(
    recommender: HomeRecommenderState,
    videos: List<Video>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (HomeAction) -> Unit,
    onRefused: (Video) -> Unit,
) {
    val byUrl = videos.associateBy { it.url }
    val shelves = recommender.rows.mapNotNull { row ->
        row.videoUrls.mapNotNull(byUrl::get).takeIf { it.isNotEmpty() }?.let { row to it }
    }
    shelves.forEachIndexed { index, (row, listed) ->
        item(key = "row-${row.id}", span = { GridItemSpan(maxLineSpan) }, contentType = "recommended-row") {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                HomeShelfHeader(title = row.title, reason = stringResource(reasonLabel(row.reason)))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                    items(listed, key = { it.url }, contentType = { "row-video" }) { video ->
                        RecommendedVideo(
                            video = video,
                            refusal = recommender.refused[video.url],
                            format = VideoCardFormat.Small,
                            menuScope = menuScope,
                            onPlayVideo = onPlayVideo,
                            onOpenChannel = onOpenChannel,
                            onAction = onAction,
                            onRefused = onRefused,
                            modifier = Modifier.width(if (index == 0) FIRST_SHELF_CARD_WIDTH else SHELF_CARD_WIDTH),
                            listedIn = HiddenPlace.Continue.takeIf { row.reason == CONTINUE_REASON },
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyGridScope.recommendedGrid(
    recommender: HomeRecommenderState,
    videos: List<Video>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (HomeAction) -> Unit,
    onRefused: (Video) -> Unit,
) {
    val continued = recommender.rows.filter { it.reason == CONTINUE_REASON }.flatMapTo(mutableSetOf()) { it.videoUrls }
    gridItems(recommender.flatVideos(videos), key = { "grid-${it.url}" }, contentType = { "grid-video" }) { video ->
        RecommendedVideo(
            video = video,
            refusal = recommender.refused[video.url],
            format = VideoCardFormat.Large,
            menuScope = menuScope,
            onPlayVideo = onPlayVideo,
            onOpenChannel = onOpenChannel,
            onAction = onAction,
            onRefused = onRefused,
            listedIn = HiddenPlace.Continue.takeIf { video.url in continued },
        )
    }
}

@Composable
private fun RecommendedVideo(
    video: Video,
    refusal: VideoRefusal?,
    format: VideoCardFormat,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (HomeAction) -> Unit,
    onRefused: (Video) -> Unit,
    modifier: Modifier = Modifier,
    listedIn: HiddenPlace? = null,
) {
    if (refusal != null) {
        RefusedVideo(
            large = format == VideoCardFormat.Large,
            onUndo = { onAction(HomeAction.UndoRefusal(video.url)) },
            modifier = modifier,
        )
    } else {
        VideoCard(
            video = video,
            modifier = modifier,
            format = format,
            onClick = { onPlayVideo(video.url) },
            onChannelClick = { onOpenChannel(video.uploaderUrl) },
            onMenuAction = { action -> menuScope.onAction(action, video) },
            menuItemState = menuScope.stateFor(video, listedIn),
            action = {
                NotForMeButton(
                    onClick = {
                        onAction(HomeAction.NotForMe(video))
                        onRefused(video)
                    },
                )
            },
        )
    }
}

internal fun HomeRecommenderState.flatVideos(videos: List<Video>): List<Video> {
    val byUrl = videos.associateBy { it.url }
    return rows.flatMap { it.videoUrls }.distinct().mapNotNull(byUrl::get)
}

internal fun HomeRecommenderState.hasContinueRow(): Boolean =
    personalized && rows.any { it.reason == CONTINUE_REASON }

/** Leaves in the Continue watching row only the videos of [keptUrls]; the other rows are untouched. */
internal fun HomeRecommenderState.withContinueRow(keptUrls: Set<String>): HomeRecommenderState =
    if (!hasContinueRow()) this else copy(
        rows = rows.map { row ->
            if (row.reason == CONTINUE_REASON) row.copy(videoUrls = row.videoUrls.filter { it in keptUrls }) else row
        },
    )

private const val CONTINUE_REASON = "continue"

private val FIRST_SHELF_CARD_WIDTH = 288.dp
private val SHELF_CARD_WIDTH = 172.dp
