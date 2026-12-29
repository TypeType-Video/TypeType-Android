package dev.typetype.android.feature.menu

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.LocalAppSnackbarHost
import dev.typetype.android.core.ui.components.LocalPlayOnTv
import dev.typetype.android.core.ui.components.VideoMenuAction
import dev.typetype.android.core.ui.components.VideoMenuItemState
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.core.ui.share.ShareChooserSheet
import dev.typetype.android.domain.actions.HiddenPlace
import dev.typetype.android.domain.actions.VideoMarks
import dev.typetype.android.domain.actions.titleMatchesBlockedKeyword
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.navigation.canonicalVideoIdentity
import dev.typetype.android.domain.usersettings.UserSettings

@Stable
class VideoMenuScope(
    val watchedUrls: Set<String>,
    val blockedVideoUrls: Set<String>,
    val blockedChannelUrls: Set<String>,
    val blockedKeywords: Set<String>,
    private val visibility: ContentVisibility = ContentVisibility(),
    private val positions: Map<String, Long> = emptyMap(),
    private val onNeedProgress: (List<String>) -> Unit = {},
    private val liked: Set<String>,
    private val marks: VideoMarks = VideoMarks(),
    private val watchLater: Set<String>,
    val onAction: (VideoMenuAction, Video) -> Unit,
) {
    fun stateFor(video: Video, listedIn: HiddenPlace? = null): VideoMenuItemState = VideoMenuItemState(
        isLiked = canonicalVideoIdentity(video.url) in liked,
        isDisliked = canonicalVideoIdentity(video.url) in marks.disliked,
        isInWatchLater = canonicalVideoIdentity(video.url) in watchLater,
        isWatched = canonicalVideoIdentity(video.url) in watchedUrls,
        progressFraction = progressFraction(video),
        listedIn = listedIn,
    )

    @Composable
    fun TrackProgress(videos: List<Video>) {
        val urls = videos.map(Video::url)
        LaunchedEffect(urls) { onNeedProgress(urls) }
    }

    private fun progressFraction(video: Video): Float {
        val position = positions[canonicalVideoIdentity(video.url)] ?: return 0f
        val durationMs = video.durationSeconds * 1_000
        return if (durationMs > 0) (position.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    }

    fun isHidden(video: Video): Boolean =
        canonicalVideoIdentity(video.url) in blockedVideoUrls ||
            video.uploaderUrl in blockedChannelUrls ||
            titleMatchesBlockedKeyword(video.title, blockedKeywords) ||
            visibility.hideMembersOnlyContent && video.requiresMembership

    val familyListOnly: Boolean get() = visibility.familyListOnly

    fun isHiddenFromSubscriptions(video: Video): Boolean =
        isHidden(video) ||
            canonicalVideoIdentity(video.url) in marks.hiddenFrom(HiddenPlace.Subscriptions) ||
            visibility.hideWatchedSubscriptionVideos && canonicalVideoIdentity(video.url) in watchedUrls

    fun isHiddenFromContinue(video: Video): Boolean =
        canonicalVideoIdentity(video.url) in marks.hiddenFrom(HiddenPlace.Continue)
}

data class ContentVisibility(
    val hideMembersOnlyContent: Boolean = false,
    val familyListOnly: Boolean = false,
    val hideWatchedSubscriptionVideos: Boolean = false,
)

internal fun UserSettings.contentVisibility() = ContentVisibility(
    hideMembersOnlyContent = hideMembersOnlyContent,
    familyListOnly = accessMode == "allow_list",
    hideWatchedSubscriptionVideos = hideWatchedSubscriptionVideos,
)

@Composable
fun rememberVideoMenuScope(
    onOpenChannel: (channelUrl: String) -> Unit,
    quietLikes: Boolean = false,
): VideoMenuScope {
    val viewModel: VideoMenuHandlerViewModel = hiltViewModel()
    val tvQueue: TvQueueViewModel = hiltViewModel()
    val tvChoice by tvQueue.choice.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val liked by viewModel.likedUrls.collectAsStateWithLifecycle()
    val watchLater by viewModel.watchLaterUrls.collectAsStateWithLifecycle()
    val marks by viewModel.marks.collectAsStateWithLifecycle()
    val watched by viewModel.watchedUrls.collectAsStateWithLifecycle()
    val blockedVideos by viewModel.blockedVideoUrls.collectAsStateWithLifecycle()
    val blockedChannels by viewModel.blockedChannelUrls.collectAsStateWithLifecycle()
    val blockedKeywords by viewModel.blockedKeywords.collectAsStateWithLifecycle()
    val visibility by viewModel.contentVisibility.collectAsStateWithLifecycle()
    val progress: WatchProgressViewModel = hiltViewModel()
    val positions by progress.positions.collectAsStateWithLifecycle()
    val serverBaseUrl = LocalServerBaseUrl.current
    val playOnTv = LocalPlayOnTv.current

    var pickerVideo by remember { mutableStateOf<Video?>(null) }
    var downloadVideo by remember { mutableStateOf<Video?>(null) }
    var shareVideoUrl by remember { mutableStateOf<String?>(null) }

    val effectiveHost: SnackbarHostState =
        LocalAppSnackbarHost.current ?: remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.snackbar_undo)
    // A screen that already answers a like on the picture itself does not need the sentence as well.
    val likeSentences = setOf(stringResource(R.string.snackbar_liked), stringResource(R.string.snackbar_unliked))
    LaunchedEffect(viewModel, effectiveHost, undoLabel, quietLikes) {
        viewModel.events.collect { event ->
            when (event) {
                is VideoMenuEvent.Snackbar -> if (!(quietLikes && event.message in likeSentences)) {
                    val answer = effectiveHost.showSnackbar(
                        message = event.message,
                        actionLabel = undoLabel.takeIf { event.onUndo != null },
                        duration = if (event.onUndo != null) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                    if (answer == SnackbarResult.ActionPerformed) event.onUndo?.invoke()
                }
            }
        }
    }

    val resources = LocalResources.current
    LaunchedEffect(tvQueue, effectiveHost) {
        tvQueue.messages.collect { message ->
            effectiveHost.showSnackbar(message.tv?.let { resources.getString(message.text, it) } ?: resources.getString(message.text))
        }
    }

    tvChoice?.let { choice ->
        TvPickerSheet(tvs = choice.tvs, onChoose = tvQueue::choose, onDismiss = tvQueue::dismiss)
    }

    shareVideoUrl?.let { videoUrl ->
        ShareChooserSheet(
            serverBaseUrl = serverBaseUrl,
            videoUrl = videoUrl,
            onDismiss = { shareVideoUrl = null },
        )
    }

    pickerVideo?.let { video ->
        PlaylistPickerSheet(
            playlists = playlists,
            isInFlight = false,
            onAddToPlaylist = { id ->
                viewModel.addToPlaylist(id, video)
                pickerVideo = null
            },
            onCreatePlaylist = { name ->
                viewModel.createPlaylistAndAdd(name, video)
                pickerVideo = null
            },
            onDismiss = { pickerVideo = null },
        )
    }

    downloadVideo?.let { video ->
        DownloadSelectionSheet(
            isInFlight = false,
            onSelect = { selection ->
                viewModel.download(video, selection)
                downloadVideo = null
            },
            onDismiss = { downloadVideo = null },
        )
    }

    val onAction: (VideoMenuAction, Video) -> Unit = { action, video ->
        when (action) {
            VideoMenuAction.PlayOnTv -> playOnTv?.invoke(video.url)
            VideoMenuAction.PlayNextOnTv -> tvQueue.queue(video, next = true)
            VideoMenuAction.AddToTvQueue -> tvQueue.queue(video, next = false)
            VideoMenuAction.PlayNext -> viewModel.playNext(video)
            VideoMenuAction.AddToQueue -> viewModel.addToQueue(video)
            VideoMenuAction.ToggleLike -> viewModel.toggleLike(video)
            VideoMenuAction.ToggleDislike -> viewModel.toggleDislike(video)
            is VideoMenuAction.HideFrom -> viewModel.hide(video, action.place)
            VideoMenuAction.ToggleWatchLater -> viewModel.toggleWatchLater(
                video,
                canonicalVideoIdentity(video.url) in watchLater,
            )
            VideoMenuAction.AddToPlaylist -> pickerVideo = video
            VideoMenuAction.ToggleWatched -> viewModel.toggleWatched(
                video,
                canonicalVideoIdentity(video.url) in watched,
            )
            VideoMenuAction.Download -> downloadVideo = video
            VideoMenuAction.Share -> shareVideoUrl = video.url
            VideoMenuAction.OpenChannel -> onOpenChannel(video.uploaderUrl)
            VideoMenuAction.BlockVideo -> viewModel.blockVideo(video)
            VideoMenuAction.BlockChannel -> viewModel.blockChannel(video)
        }
    }

    return remember(
        liked,
        marks,
        watchLater,
        watched,
        blockedVideos,
        blockedChannels,
        blockedKeywords,
        visibility,
        positions,
    ) {
        VideoMenuScope(
            watchedUrls = watched,
            blockedVideoUrls = blockedVideos,
            blockedChannelUrls = blockedChannels,
            blockedKeywords = blockedKeywords,
            visibility = visibility,
            positions = positions,
            onNeedProgress = progress::load,
            liked = liked,
            marks = marks,
            watchLater = watchLater,
            onAction = onAction,
        )
    }
}
