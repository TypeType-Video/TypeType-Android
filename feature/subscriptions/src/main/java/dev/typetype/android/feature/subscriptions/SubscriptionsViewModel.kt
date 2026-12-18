package dev.typetype.android.feature.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.data.account.ActiveAccountScope
import dev.typetype.android.data.network.NetworkAvailabilityObserver
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.feed.SubscriptionsPage
import dev.typetype.android.domain.feed.Video
import dev.typetype.android.domain.library.VideoMetaRepository
import dev.typetype.android.domain.library.cacheVideos
import dev.typetype.android.domain.subscriptions.SubscriptionFeedSelection
import dev.typetype.android.domain.subscriptions.SubscriptionsRepository
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val feedRepository: HomeFeedRepository,
    private val videoMetaRepository: VideoMetaRepository,
    private val errorMapper: UserErrorMapper,
    private val subscriptionsRepository: SubscriptionsRepository,
    private val channelsProvider: SubscriptionChannelsProvider,
    private val activeAccountScope: ActiveAccountScope,
    private val networkAvailabilityObserver: NetworkAvailabilityObserver,
) : ViewModel() {

    private val _state = kotlinx.coroutines.flow.MutableStateFlow(SubscriptionsState(isLoading = true))
    val state = _state.asStateFlow()
    private val syncStatus = SubscriptionsSyncStatus(subscriptionsRepository, errorMapper, viewModelScope, _state)

    private var requestJob: Job? = null
    private val watch = SubscriptionsWatch {
        feedRepository.loadSubscriptionsFeed(null, SUBSCRIPTIONS_PAGE_SIZE, selection = feedSelection)
    }
    private var openedAtMillis = 0L
    private var nextCursor: String? = null
    private var generation: Long? = null
    private var persistCurrentGeneration = true
    private var continuationVideos: List<Video> = emptyList()
    private val networkRecovery = SubscriptionsRecovery()
    private val feedSelection: SubscriptionFeedSelection get() = _state.value.feedSelection

    init {
        syncStatus.observe()
        observeChannels()
        observeWait()
        observeAccountChanges()
        observeNetworkRecovery()
        refresh()
    }

    fun onAction(action: SubscriptionsAction) {
        when (action) {
            SubscriptionsAction.OnRefresh -> refresh()
            SubscriptionsAction.OnGroupsChanged -> reloadFeed()
            SubscriptionsAction.OnLoadMore -> loadMore()
            SubscriptionsAction.OnRetrySync -> syncStatus.retry()
            is SubscriptionsAction.OnTabSelect -> _state.update { it.copy(selectedTab = action.tab) }
            is SubscriptionsAction.OnSelectFeed -> selectFeed(action.selection)
        }
    }

    private fun selectFeed(selection: SubscriptionFeedSelection) {
        if (selection == _state.value.feedSelection) return
        _state.update { it.copy(feedSelection = selection, videos = emptyList(), hasMore = false) }
        refresh()
    }

    private fun observeChannels() {
        viewModelScope.launch {
            channelsProvider.channels.collect { channels -> _state.update { it.copy(channels = channels) } }
        }
    }

    private fun observeWait() {
        viewModelScope.launch {
            feedRepository.subscriptionsWait.collect { wait -> _state.update { it.copy(wait = wait) } }
        }
    }

    private fun observeAccountChanges() {
        viewModelScope.launch {
            activeAccountScope.observe().filterNotNull().drop(1).collect {
                requestJob?.cancel()
                nextCursor = null
                generation = null
                persistCurrentGeneration = true
                networkRecovery.clear()
                _state.value = SubscriptionsState(isLoading = true)
                continuationVideos = emptyList()
                refresh()
            }
        }
    }

    private fun refresh() {
        refreshFeed()
        viewModelScope.launch { channelsProvider.refresh() }
    }

    // The first-page merge keeps already loaded videos, which would bring back a channel a group change just hid.
    private fun reloadFeed() {
        _state.update { it.copy(videos = emptyList(), hasMore = false) }
        refreshFeed()
    }

    private fun refreshFeed() {
        networkRecovery.clear()
        requestJob?.cancel()
        openedAtMillis = System.currentTimeMillis()
        continuationVideos = _state.value.videos
        requestJob = viewModelScope.launch { loadFirstPage() }
    }

    private suspend fun loadFirstPage() {
        nextCursor = null
        generation = null
        if (_state.value.videos.isEmpty() && feedSelection == SubscriptionFeedSelection.All) {
            val cached = feedRepository.loadCachedSubscriptionsFeedOrEmpty()
            if (cached.isNotEmpty()) _state.update { it.copy(videos = cached) }
        }
        val hadCachedContent = _state.value.videos.isNotEmpty()
        _state.update {
            it.copy(
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null,
                errorRequestId = null,
                loadMoreError = false,
            )
        }
        feedRepository.loadSubscriptionsFeed(null, SUBSCRIPTIONS_PAGE_SIZE, selection = feedSelection).fold(
            onSuccess = { page -> acceptFirstPage(page, hadCachedContent) },
            onFailure = ::showRefreshFailure,
        )
    }

    private suspend fun acceptFirstPage(page: SubscriptionsPage, hadCachedContent: Boolean) {
        generation = page.generation
        networkRecovery.clear()
        nextCursor = page.nextCursor
        persistCurrentGeneration = feedSelection == SubscriptionFeedSelection.All &&
            (!page.refreshing || !hadCachedContent)
        val isPersisting = persistCurrentGeneration
        val preservesContinuation = continuationVideos.isNotEmpty()
        val videos = if (preservesContinuation) {
            mergeSubscriptionFirstPage(continuationVideos, page.videos)
        } else {
            page.videos.distinctBy { video -> video.url }
        }
        continuationVideos = emptyList()
        _state.update {
            it.copy(
                isLoading = false,
                isLoadingMore = isPersisting,
                videos = videos,
                hasMore = page.hasMore || preservesContinuation,
                generatedAtMillis = page.generatedAtMillis,
                showsNewVideosAtTop = System.currentTimeMillis() - openedAtMillis < JUST_OPENED_MILLIS,
                errorMessage = null,
                errorRequestId = null,
                loadMoreError = false,
            )
        }
        if (isPersisting) persistPage(videos, append = false)
        _state.update { it.copy(isLoadingMore = false) }
        watch.answered(page.refreshing)
    }

    private fun loadMore() {
        val cursor = nextCursor ?: return
        val expectedGeneration = generation ?: return
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        networkRecovery.clear()
        requestJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoadingMore = true,
                    loadMoreError = false,
                    errorMessage = null,
                    errorRequestId = null,
                )
            }
            feedRepository.loadSubscriptionsFeed(
                cursor = cursor,
                limit = SUBSCRIPTIONS_PAGE_SIZE,
                expectedGeneration = expectedGeneration,
                selection = feedSelection,
            ).fold(
                onSuccess = { page -> acceptContinuation(page) },
                onFailure = { failure ->
                    if (failure.requiresSubscriptionsPaginationRestart()) {
                        requestJob = viewModelScope.launch { loadFirstPage() }
                    } else {
                        networkRecovery.schedule(failure, SubscriptionsRecoveryRequest.Pagination)
                        val details = feedFailureDetails(failure)
                        _state.update {
                            it.copy(
                                isLoadingMore = false,
                                loadMoreError = true,
                                errorMessage = details.message,
                                errorRequestId = details.requestId,
                            )
                        }
                    }
                },
            )
        }
    }

    private suspend fun acceptContinuation(page: SubscriptionsPage) {
        networkRecovery.clear()
        nextCursor = page.nextCursor
        val isPersisting = persistCurrentGeneration
        _state.update {
            it.copy(
                isLoadingMore = isPersisting,
                videos = (it.videos + page.videos).distinctBy { video -> video.url },
                hasMore = page.hasMore,
                loadMoreError = false,
                errorMessage = null,
                errorRequestId = null,
            )
        }
        if (isPersisting) persistPage(page.videos, append = true)
        _state.update { it.copy(isLoadingMore = false) }
    }

    suspend fun watchForNewVideos() = watch.run { page ->
        val current = _state.value
        val busy = current.isLoading || current.isLoadingMore
        if (!busy && page.generation != generation) acceptFirstPage(page, hadCachedContent = true)
        !busy
    }

    private suspend fun persistPage(videos: List<Video>, append: Boolean) {
        try {
            videoMetaRepository.cacheVideos(videos)
            feedRepository.cacheSubscriptionsFeed(videos, append)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            showRefreshFailure(failure, recoverAfterNetworkChange = false)
        }
    }

    private fun showRefreshFailure(
        failure: Throwable,
        recoverAfterNetworkChange: Boolean = true,
    ) {
        if (recoverAfterNetworkChange) {
            networkRecovery.schedule(failure, SubscriptionsRecoveryRequest.Refresh)
        }
        val details = feedFailureDetails(failure)
        _state.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                errorMessage = details.message,
                errorRequestId = details.requestId,
            )
        }
    }

    private fun observeNetworkRecovery() {
        viewModelScope.launch {
            networkAvailabilityObserver.states.drop(1).collect { network ->
                when (networkRecovery.takeWhenAvailable(network.isAvailable)) {
                    SubscriptionsRecoveryRequest.Refresh -> refresh()
                    SubscriptionsRecoveryRequest.Pagination -> loadMore()
                    null -> Unit
                }
            }
        }
    }

    private fun feedFailureDetails(failure: Throwable) = errorMapper.details(
        failure,
        R.string.subscriptions_failed,
        missingRes = R.string.error_subscription_group_not_found,
    )

    private companion object {
        const val SUBSCRIPTIONS_PAGE_SIZE = 30
        const val JUST_OPENED_MILLIS = 15_000L
    }
}
