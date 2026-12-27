package dev.typetype.android.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.VideoCardSkeleton
import dev.typetype.android.core.ui.components.videoGridStyle
import dev.typetype.android.core.ui.theme.Space

@Composable
fun TwitchCategoryRouteScreen(
    viewModel: TwitchCategoryViewModel,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TwitchCategoryContent(
        state = state,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onNavigateBack = onNavigateBack,
        onRetry = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onToggleLanguage = viewModel::toggleLanguage,
        onClearLanguages = viewModel::clearLanguages,
    )
}

/** The lives of one category, in the languages chosen in the Live tab: each one shown is removable here. */
@Composable
internal fun TwitchCategoryContent(
    state: TwitchCategoryState,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleLanguage: (String) -> Unit,
    onClearLanguages: () -> Unit,
) {
    val grid = videoGridStyle()
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xs, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.settings_back))
            }
            Text(
                text = state.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
        if (state.languages.isNotEmpty()) ActiveLiveFilters(null, state.languages, {}, onToggleLanguage)
        LazyVerticalGrid(
            columns = grid.cells,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.lg),
            horizontalArrangement = Arrangement.spacedBy(Space.lg),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            when {
                state.isLoading -> items(SKELETONS, key = { "category-skeleton-$it" }) { VideoCardSkeleton(grid.format()) }
                state.errorMessage != null -> item(key = "category-error", span = { GridItemSpan(maxLineSpan) }) {
                    AnimatedError(message = state.errorMessage, requestId = state.errorRequestId, onRetry = onRetry)
                }
                state.videos.isEmpty() -> item(key = "category-empty", span = { GridItemSpan(maxLineSpan) }) {
                    val filtered = state.languages.isNotEmpty()
                    EmptyState(
                        title = stringResource(R.string.live_empty),
                        message = stringResource(R.string.live_empty_filtered).takeIf { filtered },
                        actionLabel = stringResource(R.string.live_filters_reset).takeIf { filtered },
                        onAction = onClearLanguages,
                    )
                }
            }
            itemsIndexed(state.videos, key = { _, video -> video.url }, contentType = { _, _ -> "live-video" }) { index, video ->
                LiveCard(video, grid.format(leads = index == 0), onPlayVideo, onOpenChannel)
            }
            item(key = "category-pagination", span = { GridItemSpan(maxLineSpan) }) {
                LazyPaginationFooter(state.cursor, state.isLoadingMore, state.loadMoreError, onLoadMore)
            }
        }
    }
}

private const val SKELETONS = 6
