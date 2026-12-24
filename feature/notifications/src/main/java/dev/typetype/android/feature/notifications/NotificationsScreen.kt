package dev.typetype.android.feature.notifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AnimatedError
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.components.FullScreenLoader
import dev.typetype.android.core.ui.components.LazyPaginationFooter
import dev.typetype.android.core.ui.components.PageTopBar
import dev.typetype.android.core.ui.components.RequestIdRow
import dev.typetype.android.core.ui.theme.Space

@Composable
fun NotificationsRoute(
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onChooseChannels: () -> Unit = {},
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationsScreen(
        state = state,
        onNavigateBack = onNavigateBack,
        onPlayVideo = onPlayVideo,
        onAction = viewModel::onAction,
        onChooseChannels = onChooseChannels,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: NotificationsState,
    onNavigateBack: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onAction: (NotificationsAction) -> Unit,
    onChooseChannels: () -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PageTopBar(
            title = stringResource(R.string.notifications_title),
            onNavigateBack = onNavigateBack,
            subtitle = state.unreadCount.takeIf { it > 0 }?.let {
                pluralStringResource(R.plurals.notifications_unread_count, it, it)
            },
            actions = {
                if (state.unreadCount > 0) {
                    IconButton(
                        onClick = { onAction(NotificationsAction.MarkAllRead) },
                        enabled = !state.isMarkingRead,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DoneAll,
                            contentDescription = stringResource(R.string.notifications_mark_all_read),
                        )
                    }
                }
            },
        )
        if (state.isMarkingRead) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.items.isNotEmpty(),
            onRefresh = { onAction(NotificationsAction.Retry) },
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.isLoading && state.items.isEmpty() -> FullScreenLoader()
                    state.errorMessage != null && state.items.isEmpty() -> AnimatedError(
                        message = state.errorMessage,
                        requestId = state.errorRequestId,
                        onRetry = { onAction(NotificationsAction.Retry) },
                    )
                    state.items.isEmpty() -> EmptyState(
                        title = stringResource(R.string.notifications_empty),
                        message = stringResource(R.string.notifications_empty_hint),
                        actionLabel = stringResource(R.string.notifications_choose_channels),
                        onAction = onChooseChannels,
                    )
                    else -> NotificationList(state, onPlayVideo, onAction)
                }
            }
        }
    }
}

@Composable
private fun NotificationList(
    state: NotificationsState,
    onPlayVideo: (String) -> Unit,
    onAction: (NotificationsAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Space.edge, end = Space.edge, bottom = Space.xl),
    ) {
        state.actionErrorMessage?.let { message ->
            item(key = "action-error") {
                Column(modifier = Modifier.fillMaxWidth().padding(Space.sm)) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    state.actionErrorRequestId?.let { RequestIdRow(requestId = it) }
                }
            }
        }
        items(
            items = state.items,
            key = { item -> "${item.type}:${item.watchUrl}:${item.video.id}:${item.createdAtMillis}" },
            contentType = { "notification" },
        ) { item ->
            NotificationRow(
                item = item,
                onOpenVideo = { onPlayVideo(item.watchUrl) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "notifications-pagination") {
            LazyPaginationFooter(
                continuationKey = state.nextPage,
                isLoading = state.isLoadingMore,
                hasError = state.loadMoreError,
                onLoadMore = { onAction(NotificationsAction.LoadMore) },
            )
        }
    }
}
