package dev.typetype.android.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.typetype.android.R
import dev.typetype.android.core.ui.error.UserErrorMapper
import dev.typetype.android.domain.feed.HomeFeedRepository
import dev.typetype.android.domain.library.LibraryRepository
import dev.typetype.android.domain.library.VideoMetaRepository
import dev.typetype.android.domain.preferences.PreferencesRepository
import dev.typetype.android.domain.recommendations.RecommenderFeedbackRepository
import dev.typetype.android.domain.recommendations.RecommenderSettingsRepository
import dev.typetype.android.domain.server.Server
import dev.typetype.android.domain.server.ServerRepository
import dev.typetype.android.domain.services.PluginServicesRepository
import dev.typetype.android.domain.usersettings.UserSettings
import dev.typetype.android.domain.usersettings.UserSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

private const val CONTINUE_WATCHING_LIMIT = 12

@HiltViewModel
class HomeViewModel @Inject constructor(
    serverRepository: ServerRepository,
    feedRepository: HomeFeedRepository,
    private val libraryRepository: LibraryRepository,
    videoMetaRepository: VideoMetaRepository,
    private val userSettingsRepository: UserSettingsRepository,
    errorMapper: UserErrorMapper,
    recommenderSettings: RecommenderSettingsRepository,
    recommenderFeedback: RecommenderFeedbackRepository,
    private val preferencesRepository: PreferencesRepository,
    private val pluginServicesRepository: PluginServicesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state = _state.asStateFlow()

    private var supportingContentJob: Job? = null
    private val feed = HomeFeedLoader(
        scope = viewModelScope,
        state = _state,
        feedRepository = feedRepository,
        videoMetaRepository = videoMetaRepository,
        errorDetails = { errorMapper.details(it, R.string.home_feed_failed) },
    )
    private val recommender = HomeRecommenderController(
        scope = viewModelScope,
        state = _state,
        settings = recommenderSettings,
        feedback = recommenderFeedback,
        onEnabled = feed::refresh,
    )

    init {
        viewModelScope.launch {
            var observedServerId: String? = null
            serverRepository.observeCurrentServer().collect { server ->
                val shouldRefresh = shouldRefreshHomeForServer(observedServerId, server)
                val instanceChanged = observedServerId != null
                observedServerId = server?.id
                val available = server?.recommender?.available == true
                _state.update { it.copy(currentServer = server, recommender = it.recommender.copy(available = available)) }
                if (shouldRefresh) {
                    if (instanceChanged) feed.restart() else feed.refresh()
                    refreshSupportingContent()
                }
            }
        }
        viewModelScope.launch {
            libraryRepository.observeContinueWatching(CONTINUE_WATCHING_LIMIT).collect { items ->
                _state.update { it.copy(continueWatching = items) }
            }
        }
        viewModelScope.launch {
            preferencesRepository.observe().collect { prefs ->
                _state.update { it.copy(layout = prefs.homeLayout) }
            }
        }
        viewModelScope.launch {
            var previousService = _state.value.defaultService
            var settingsKnown = false
            var previous = UserSettings()
            userSettingsRepository.observe().collect { settings ->
                val service = pluginServicesRepository.effectiveService(settings.defaultService)
                _state.update {
                    it.copy(
                        hideHomeRecommendations = settings.hideHomeRecommendations,
                        hideContinueWatching = settings.hideContinueWatching,
                        defaultService = service,
                    )
                }
                if (shouldRefreshHomeForService(previousService, service, _state.value.currentServer)) {
                    if (settingsKnown) feed.restart() else feed.refresh()
                } else if (musicChoiceChanged(previous, settings)) {
                    feed.refresh()
                }
                settingsKnown = true
                previousService = service
                previous = settings
            }
        }
    }

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.OnRefresh -> {
                feed.refresh()
                refreshSupportingContent()
            }
            HomeAction.OnLoadMore -> feed.loadMore()
            HomeAction.EnableRecommendations -> recommender.enable()
            HomeAction.DismissWelcome -> recommender.dismissWelcome()
            is HomeAction.NotForMe -> recommender.notForMe(action.video)
            is HomeAction.ExplainRefusal -> recommender.explain(action.video, action.reason)
            is HomeAction.UndoRefusal -> recommender.undo(action.videoUrl)
            is HomeAction.RatePage -> recommender.ratePage(action.good)
            is HomeAction.ChoosePageReason -> recommender.choosePageReason(action.reason)
            is HomeAction.SendPageVerdict -> recommender.sendPageVerdict(action.comment)
            is HomeAction.SetLayout -> viewModelScope.launch { preferencesRepository.setHomeLayout(action.layout) }
            // Asked only when the list opens: the home does not need the plugins to start.
            HomeAction.LoadServices -> viewModelScope.launch {
                pluginServicesRepository.searchable().onSuccess { plugins ->
                    _state.update { it.copy(pluginServices = plugins) }
                }
            }
            is HomeAction.SetService -> viewModelScope.launch {
                userSettingsRepository.update { it.copy(defaultService = action.service) }
            }
        }
    }

    private fun refreshSupportingContent() {
        supportingContentJob?.cancel()
        supportingContentJob = viewModelScope.launch {
            supervisorScope {
                launch { libraryRepository.refreshHistory() }
                launch { userSettingsRepository.refresh() }
            }
            recommender.refreshEnabled()
        }
    }
}

internal fun shouldRefreshHomeForServer(previousServerId: String?, server: Server?): Boolean =
    server != null && server.id != previousServerId

internal fun shouldRefreshHomeForService(previousService: Int, service: Int, server: Server?): Boolean =
    server != null && service != previousService

/** The placeholder settings before the first answer do not know the choice, so the answer itself reloads nothing. */
internal fun musicChoiceChanged(previous: UserSettings, current: UserSettings): Boolean =
    previous.supportsHideMusicOnHome && current.supportsHideMusicOnHome &&
        previous.hideMusicOnHome != current.hideMusicOnHome
