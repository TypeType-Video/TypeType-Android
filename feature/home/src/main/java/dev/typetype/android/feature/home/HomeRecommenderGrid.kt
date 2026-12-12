package dev.typetype.android.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.components.VideoCard
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.feature.menu.VideoMenuScope

internal fun LazyGridScope.recommendedRows(
    recommender: HomeRecommenderState,
    videos: List<Video>,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (HomeAction) -> Unit,
) {
    val byUrl = videos.associateBy { it.url }
    recommender.rows.forEach { row ->
        val listed = row.videoUrls.mapNotNull(byUrl::get)
        if (listed.isEmpty()) return@forEach
        item(key = "row-${row.id}", span = { GridItemSpan(maxLineSpan) }, contentType = "recommended-row") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeRowHeader(title = row.title, reason = row.reason)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(listed, key = { it.url }, contentType = { "row-video" }) { video ->
                        RecommendedVideo(
                            video = video,
                            refusal = recommender.refused[video.url],
                            menuScope = menuScope,
                            onPlayVideo = onPlayVideo,
                            onOpenChannel = onOpenChannel,
                            onAction = onAction,
                            modifier = Modifier.width(ROW_CARD_WIDTH),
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
) {
    val continued = recommender.rows.filter { it.reason == CONTINUE_REASON }.flatMapTo(mutableSetOf()) { it.videoUrls }
    gridItems(recommender.flatVideos(videos), key = { "grid-${it.url}" }, contentType = { "grid-video" }) { video ->
        RecommendedVideo(
            video = video,
            refusal = recommender.refused[video.url],
            menuScope = menuScope,
            onPlayVideo = onPlayVideo,
            onOpenChannel = onOpenChannel,
            onAction = onAction,
            listedIn = HiddenPlace.Continue.takeIf { video.url in continued },
        )
    }
}

@androidx.compose.runtime.Composable
private fun RecommendedVideo(
    video: Video,
    refusal: VideoRefusal?,
    menuScope: VideoMenuScope,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    listedIn: HiddenPlace? = null,
) {
    Column(modifier = modifier) {
        if (refusal != null) {
            RefusedVideoCard(
                refusal = refusal,
                onExplain = { reason -> onAction(HomeAction.ExplainRefusal(video, reason)) },
                onUndo = { onAction(HomeAction.UndoRefusal(video.url)) },
            )
        } else {
            VideoCard(
                video = video,
                onClick = { onPlayVideo(video.url) },
                onChannelClick = { onOpenChannel(video.uploaderUrl) },
                onMenuAction = { action -> menuScope.onAction(action, video) },
                menuItemState = menuScope.stateFor(video, listedIn),
            )
            NotForMeButton(onClick = { onAction(HomeAction.NotForMe(video)) })
        }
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

private val ROW_CARD_WIDTH = 280.dp
