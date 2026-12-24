package dev.typetype.android

import dev.typetype.android.core.ui.navigation.LiveRoute
import dev.typetype.android.core.ui.navigation.TwitchChannelRoute
import dev.typetype.android.feature.live.TwitchChannelRouteScreen
import dev.typetype.android.feature.live.TwitchChannelViewModel
import dev.typetype.android.feature.live.LiveRouteScreen
import dev.typetype.android.feature.live.LiveViewModel
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.typetype.android.core.ui.branding.DeArrowBrandingViewModel
import dev.typetype.android.core.ui.branding.LocalDeArrowBranding
import dev.typetype.android.core.ui.navigation.AboutRoute
import dev.typetype.android.core.ui.navigation.AppUpdatesRoute
import dev.typetype.android.core.ui.navigation.AccountsRoute
import dev.typetype.android.core.ui.navigation.LinkedAccountsRoute
import dev.typetype.android.core.ui.navigation.AddServerRoute
import dev.typetype.android.core.ui.navigation.AppearanceRoute
import dev.typetype.android.core.ui.navigation.BlockedSettingsRoute
import dev.typetype.android.core.ui.navigation.ContentSettingsRoute
import dev.typetype.android.core.ui.navigation.DiagnosticsRoute
import dev.typetype.android.core.ui.navigation.HomeRoute
import dev.typetype.android.core.ui.navigation.LicensesRoute
import dev.typetype.android.core.ui.navigation.LoginRoute
import dev.typetype.android.core.ui.navigation.NotificationsRoute
import dev.typetype.android.core.ui.navigation.RemoteRoute
import dev.typetype.android.core.ui.navigation.PlayerSettingsRoute
import dev.typetype.android.core.ui.navigation.PlaylistRoute
import dev.typetype.android.core.ui.navigation.PrivacySettingsRoute
import dev.typetype.android.core.ui.navigation.ProfileSettingsRoute
import dev.typetype.android.core.ui.navigation.PublicPlaylistRoute
import dev.typetype.android.core.ui.navigation.SearchRoute
import dev.typetype.android.core.ui.navigation.SettingsRoute
import dev.typetype.android.core.ui.navigation.ShortsRoute
import dev.typetype.android.core.ui.navigation.StorageSettingsRoute
import dev.typetype.android.core.ui.navigation.SubscriptionsRoute
import dev.typetype.android.core.ui.prewarm.LocalPlaybackPrewarm
import dev.typetype.android.core.ui.prewarm.LocalSettledCardPrefetch
import dev.typetype.android.core.ui.prewarm.PlaybackPrewarm
import dev.typetype.android.core.ui.prewarm.SettledCardPrefetch
import dev.typetype.android.core.ui.share.LocalServerBaseUrl
import dev.typetype.android.domain.playback.PlaybackQueueRequest
import dev.typetype.android.domain.playback.toPlaybackQueueEntry
import dev.typetype.android.feature.home.HomeRoute as HomeRouteScreen
import dev.typetype.android.feature.home.HomeViewModel
import dev.typetype.android.feature.library.playlist.PlaylistRoute as PlaylistRouteScreen
import dev.typetype.android.feature.notifications.rememberNotificationBadge
import dev.typetype.android.feature.player.PlayerViewModel
import dev.typetype.android.feature.player.components.LocalPlaybackRecovery
import dev.typetype.android.feature.search.SearchRoute as SearchRouteScreen
import dev.typetype.android.feature.settings.about.AboutScreen
import dev.typetype.android.feature.settings.updates.AppUpdatesScreen
import dev.typetype.android.feature.settings.updates.AppUpdatesViewModel
import dev.typetype.android.feature.settings.accounts.AccountSettingsRoute as AccountSettingsRouteScreen
import dev.typetype.android.feature.settings.appearance.AppearanceRoute as AppearanceRouteScreen
import dev.typetype.android.feature.settings.blocked.BlockedSettingsRoute as BlockedSettingsRouteScreen
import dev.typetype.android.feature.settings.content.ContentSettingsRoute as ContentSettingsRouteScreen
import dev.typetype.android.feature.settings.linkedaccounts.LinkedAccountsRoute as LinkedAccountsRouteScreen
import dev.typetype.android.feature.settings.recommender.RecommenderSettingsRoute as RecommenderSettingsRouteScreen
import dev.typetype.android.feature.settings.diagnostics.DiagnosticsRoute as DiagnosticsRouteScreen
import dev.typetype.android.feature.settings.player.PlayerSettingsRoute as PlayerSettingsRouteScreen
import dev.typetype.android.feature.settings.privacy.PrivacySettingsRoute as PrivacySettingsRouteScreen
import dev.typetype.android.feature.settings.storage.StorageSettingsRoute as StorageSettingsRouteScreen
import dev.typetype.android.feature.shorts.ShortsRoute as ShortsRouteScreen
import dev.typetype.android.feature.subscriptions.SubscriptionsRoute as SubscriptionsRouteScreen
import dev.typetype.android.services.PlaybackRecoveryState
import kotlinx.coroutines.flow.StateFlow

@Composable
fun AppNavHost(
    startRoute: Any,
    mainViewModel: MainViewModel,
    playbackPrewarm: PlaybackPrewarm? = null,
    playbackRecovery: StateFlow<PlaybackRecoveryState>? = null,
) {
    val navController: NavHostController = rememberNavController()
    val playerHostController = remember { mainViewModel.playerHostController }
    val prefetchScope = rememberCoroutineScope()
    val settledCardPrefetch = remember(playbackPrewarm, prefetchScope) {
        playbackPrewarm?.let { SettledCardPrefetch(prefetchScope, it) }
    }
    val currentServer by mainViewModel.currentServer.collectAsStateWithLifecycle()
    val currentProfile by mainViewModel.currentProfile.collectAsStateWithLifecycle()
    val appPreferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val navigationTransitionMillis = appPreferences.appearanceMotion.navigationTransitionMillis()
    val notificationBadge by rememberNotificationBadge()
    val deArrowViewModel = hiltViewModel<DeArrowBrandingViewModel>()
    val playerViewModel = hiltViewModel<PlayerViewModel>()
    val updatesViewModel = hiltViewModel<AppUpdatesViewModel>()
    val deArrowSettings by deArrowViewModel.settings.collectAsStateWithLifecycle()
    val deArrowEnvironment = rememberDeArrowEnvironment(deArrowViewModel, deArrowSettings)
    val onPlayVideo: (String) -> Unit = { videoUrl ->
        playerHostController.openVideo(videoUrl)
    }

    MainNavigationEffect(mainViewModel, navController, playerHostController)
    AppUpdatePrompt(updatesViewModel, playerHostController)

    val onOpenChannel: (String) -> Unit = { channelUrl ->
        navController.navigateToChannel(channelUrl)
    }

    val avatarUrl = rememberProfileAvatarUrl(currentProfile, currentServer)
    val avatarFallback = currentProfile?.publicUsername?.firstOrNull()?.toString()

    CompositionLocalProvider(
        LocalServerBaseUrl provides currentServer?.baseUrl,
        LocalDeArrowBranding provides deArrowEnvironment,
        LocalPlaybackPrewarm provides playbackPrewarm,
        LocalSettledCardPrefetch provides settledCardPrefetch,
        LocalPlaybackRecovery provides (playbackRecovery ?: LocalPlaybackRecovery.current),
    ) {
    AppShell(
        navController = navController,
        playerHostController = playerHostController,
        onOpenSearch = { navController.navigate(SearchRoute) },
        onOpenNotifications = { navController.navigate(NotificationsRoute) },
        onOpenRemote = { navController.navigate(RemoteRoute()) },
        onOpenSettings = { navController.navigate(SettingsRoute) },
        onOpenAccounts = { navController.navigate(AccountsRoute) },
        onOpenLinkedAccounts = { navController.navigate(LinkedAccountsRoute) },
        onOpenProfile = { navController.navigate(ProfileSettingsRoute) },
        notificationsAvailable = notificationBadge.isAvailable,
        unreadNotificationsCount = notificationBadge.unreadCount,
        avatarUrl = avatarUrl,
        avatarFallbackLetter = avatarFallback,
        showShorts = !deArrowSettings.hideShorts,
        showLive = currentServer?.twitchEnabled == true,
        accessiblePlayerControls = appPreferences.playerAccessibleControlsEnabled,
        onPlayVideo = onPlayVideo,
        onOpenChannel = onOpenChannel,
        onClosePlayback = mainViewModel::closePlayback,
        onOpenPlaylist = { playlistUrl ->
            navController.navigate(PublicPlaylistRoute(playlistUrl)) { launchSingleTop = true }
        },
    ) { innerModifier ->
        AdaptiveSettingsHost(
            navController = navController,
            onSignOut = mainViewModel::signOut,
            modifier = innerModifier,
        ) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(navigationTransitionMillis),
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(navigationTransitionMillis),
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(navigationTransitionMillis),
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(navigationTransitionMillis),
                )
            },
        ) {
            setupDestinations(navController, mainViewModel)
            composable<HomeRoute> {
                HomeRouteScreen(
                    viewModel = hiltViewModel<HomeViewModel>(),
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                )
            }
            composable<LiveRoute> {
                LiveRouteScreen(viewModel = hiltViewModel<LiveViewModel>(), onPlayVideo = onPlayVideo, onOpenChannel = onOpenChannel)
            }
            composable<TwitchChannelRoute> {
                TwitchChannelRouteScreen(
                    viewModel = hiltViewModel<TwitchChannelViewModel>(),
                    onPlayVideo = onPlayVideo,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<SearchRoute> {
                SearchRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    onOpenPlaylist = { playlistUrl ->
                        navController.navigate(PublicPlaylistRoute(playlistUrl)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable<ShortsRoute> {
                ShortsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                    playerHostController = playerHostController,
                    playerViewModel = playerViewModel,
                )
            }
            notificationsDestination(navController, onPlayVideo)
            remoteDestination(navController)
            composable<SubscriptionsRoute> {
                SubscriptionsRouteScreen(
                    onPlayVideo = onPlayVideo,
                    onOpenChannel = onOpenChannel,
                )
            }
            libraryDestination(
                navController = navController,
                onPlayVideo = onPlayVideo,
                onOpenChannel = onOpenChannel,
            )
            composable<PlaylistRoute> {
                PlaylistRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onPlayQueue = { title, videos, shuffle, startUrl ->
                        val entries = videos.map { it.toPlaybackQueueEntry() }
                        playerHostController.openQueue(PlaybackQueueRequest(title, entries, shuffle, startUrl))
                    },
                    onOpenChannel = onOpenChannel,
                )
            }
            publicPlaylistDestination(
                navController = navController,
                playerHostController = playerHostController,
                onOpenChannel = onOpenChannel,
            )
            settingsDestinations(
                navController = navController,
                onSignOut = mainViewModel::signOut,
            )
            composable<AccountsRoute> {
                AccountSettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onAccountActivated = {
                        mainViewModel.onAccountActivated()
                        navController.navigate(HomeRoute) {
                            popUpTo(HomeRoute) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onSignIn = { serverId, accountId ->
                        navController.navigate(LoginRoute(serverId, accountId))
                    },
                    onAddInstance = { navController.navigate(AddServerRoute) },
                )
            }
            profileDestinations(navController, currentServer?.id)
            composable<AppearanceRoute> {
                AppearanceRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<ContentSettingsRoute> {
                ContentSettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<dev.typetype.android.core.ui.navigation.LinkedAccountsRoute> {
                LinkedAccountsRouteScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable<dev.typetype.android.core.ui.navigation.RecommenderSettingsRoute> {
                RecommenderSettingsRouteScreen(onNavigateBack = { navController.popBackStack() })
            }
            composable<PlayerSettingsRoute> {
                PlayerSettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<StorageSettingsRoute> {
                StorageSettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<PrivacySettingsRoute> {
                PrivacySettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<DiagnosticsRoute> {
                DiagnosticsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<BlockedSettingsRoute> {
                BlockedSettingsRouteScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
            composable<AppUpdatesRoute> {
                AppUpdatesScreen(onNavigateBack = { navController.popBackStack() }, viewModel = updatesViewModel)
            }
            composable<AboutRoute> {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenLicenses = { navController.navigate(LicensesRoute) },
                )
            }
            channelAndPodcastDestinations(
                navController = navController,
                playerHostController = playerHostController,
                onPlayVideo = onPlayVideo,
                onOpenChannel = onOpenChannel,
            )
        }
        }
    }
    }
}
