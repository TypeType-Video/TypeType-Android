package dev.typetype.android.feature.player.livechat

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.components.tallSheetFraction
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.url.buildImageUrl
import dev.typetype.android.domain.livechat.LiveChatMessage
import dev.typetype.android.domain.twitch.TwitchChatAssets
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveChatSheet(videoUrl: String, onDismiss: () -> Unit) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        LiveChatPanel(videoUrl, Modifier.fillMaxWidth().fillMaxHeight(tallSheetFraction()))
    }
}

// The chat itself, in the sheet for YouTube or docked under a Twitch live where it fills the rest of the screen.
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LiveChatPanel(videoUrl: String, modifier: Modifier, docked: Boolean = false) {
    val viewModel: LiveChatViewModel = hiltViewModel(key = "live-chat")
    val state by viewModel.state.collectAsStateWithLifecycle()
    val highlightsViewModel: TwitchChatHighlightsViewModel = hiltViewModel(key = "live-chat-highlights")
    val highlights by highlightsViewModel.state.collectAsStateWithLifecycle()
    DisposableEffect(viewModel, highlightsViewModel, videoUrl) {
        viewModel.start(videoUrl)
        highlightsViewModel.start(videoUrl)
        onDispose {
            viewModel.stop()
            highlightsViewModel.stop()
        }
    }
    // While typing, the keyboard leaves room for the last lines and the message only.
    val typing = WindowInsets.isImeVisible
    Column(modifier = modifier) {
        val canVote by highlightsViewModel.canVote.collectAsStateWithLifecycle()
        val voted by highlightsViewModel.voted.collectAsStateWithLifecycle()
        if (!typing) {
            // Under a live the chat speaks for itself: only a chat that is not running says so.
            if (!docked || state.status != LiveChatStatus.Live) {
                LiveChatHeader(state.status, titled = !docked, onRetry = { viewModel.retry(videoUrl) })
            }
            TwitchChatHighlightsCards(
                highlights,
                onHide = highlightsViewModel::hide,
                onVote = highlightsViewModel::vote.takeIf { canVote && highlights.poll?.id !in voted },
            )
        }
        LiveChatMessages(state.messages, Modifier.weight(1f), state.assets, state.selfLogin)
        TwitchChatComposer(videoUrl, state.assets)
    }
}

@Composable
private fun LiveChatHeader(status: LiveChatStatus, titled: Boolean, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (titled) {
                Text(
                    text = stringResource(R.string.live_chat_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            Text(
                text = stringResource(status.labelResource()),
                style = MaterialTheme.typography.labelMedium,
                color = if (status == LiveChatStatus.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (status == LiveChatStatus.Failed) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.state_retry)) }
        }
    }
}

@Composable
internal fun LiveChatMessages(
    messages: List<LiveChatMessage>,
    modifier: Modifier,
    assets: TwitchChatAssets = TwitchChatAssets(),
    selfLogin: String = "",
) {
    val listState = rememberLazyListState()
    // Only a finger decides whether the chat follows: where the list stands is read once, when a scroll that a
    // drag began comes to rest. Reading it at any other time would stop the following whenever three messages land
    // together or a glide is cut short by the next message, which a busy chat does all the time.
    var following by remember { mutableStateOf(true) }
    var fingerScroll by remember { mutableStateOf(false) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) fingerScroll = true }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { moving ->
            if (!moving && fingerScroll) {
                following = !listState.canScrollForward
                fingerScroll = false
            }
        }
    }
    // Each new message restarts the glide towards the end: a fast chat rolls instead of jumping line by line.
    LaunchedEffect(messages.lastOrNull()?.id) {
        if (following && !fingerScroll && messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    // The keyboard, the emotes or a turn of the phone take room from the bottom, where the newest lines are.
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.viewportSize.height }.drop(1).collect {
            val last = listState.layoutInfo.totalItemsCount - 1
            if (following && !fingerScroll && last >= 0) listState.scrollToItem(last)
        }
    }
    if (messages.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.live_chat_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().topFade(),
            contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            items(messages, key = { it.id }) { message ->
                if (message.login != null) TwitchChatLine(message, assets, selfLogin) else LiveChatMessageRow(message)
            }
        }
        // Reading older messages holds the chat still; this is the way back to the newest.
        if (!following && !fingerScroll) {
            FilledTonalButton(
                onClick = {
                    following = true
                    scope.launch { listState.scrollToItem(messages.lastIndex) }
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Space.sm),
            ) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.live_chat_newest), modifier = Modifier.padding(start = Space.sm))
            }
        }
    }
}

@Composable
private fun LiveChatMessageRow(message: LiveChatMessage) {
    Row(verticalAlignment = Alignment.Top) {
        AsyncImage(
            model = message.authorAvatarUrl?.let { buildImageUrl(LocalServerBaseUrl.current, it) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        val authorColor = if (message.moderator) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        Text(
            text = buildAnnotatedString {
                message.authorName?.let {
                    withStyle(SpanStyle(color = authorColor, fontWeight = FontWeight.Medium)) { append(it) }
                    append("  ")
                }
                append(message.text)
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = Space.md),
        )
    }
}

// The oldest lines dissolve instead of being cut under the video.
private fun Modifier.topFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = TOP_FADE.toPx()),
            size = Size(size.width, TOP_FADE.toPx()),
            blendMode = BlendMode.DstIn,
        )
    }

private val TOP_FADE = 28.dp

private fun LiveChatStatus.labelResource(): Int = when (this) {
    LiveChatStatus.Connecting -> R.string.live_chat_connecting
    LiveChatStatus.Live -> R.string.live_chat_live
    LiveChatStatus.Reconnecting -> R.string.live_chat_reconnecting
    LiveChatStatus.Ended -> R.string.live_chat_ended
    LiveChatStatus.Failed -> R.string.live_chat_failed
}
