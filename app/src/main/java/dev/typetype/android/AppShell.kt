package dev.typetype.android

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import dev.typetype.android.core.ui.components.LocalAppSnackbarHost
import dev.typetype.android.core.ui.components.LocalPlayOnTv
import dev.typetype.android.core.ui.components.LocalTopBarExtras
import dev.typetype.android.core.ui.components.TopBarExtras
import dev.typetype.android.core.ui.navigation.ChannelRoute
import dev.typetype.android.core.ui.navigation.HomeRoute
import dev.typetype.android.core.ui.navigation.NotificationsRoute
import dev.typetype.android.core.ui.navigation.PlaylistRoute
import dev.typetype.android.core.ui.navigation.PodcastRoute
import dev.typetype.android.core.ui.navigation.PublicPlaylistRoute
import dev.typetype.android.core.ui.navigation.SearchRoute
import dev.typetype.android.core.ui.navigation.ShortsRoute
import dev.typetype.android.core.ui.navigation.TwitchChannelRoute
import dev.typetype.android.core.ui.player.LocalVideoOpenOrigin
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.core.ui.player.VideoOpenOrigin
import dev.typetype.android.feature.player.components.LocalMediaController
import dev.typetype.android.feature.player.components.rememberIsInPipMode
import dev.typetype.android.feature.player.components.rememberMediaController
import dev.typetype.android.feature.player.host.PlayerHost
import kotlin.math.abs

private val WIDE_NAVIGATION_THRESHOLD = 600.dp

internal const val PLAYER_TRANSITION_STEP = 0.05f

internal fun shouldReportPlayerProgress(
    previous: Float,
    next: Float,
): Boolean = next == 0f || next == 1f ||
    abs(previous.coerceIn(0f, 1f) - next.coerceIn(0f, 1f)) >= PLAYER_TRANSITION_STEP

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    navController: NavHostController,
    playerHostController: PlayerHostController,
    onOpenSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenLinkedAccounts: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenRemote: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    notificationsAvailable: Boolean = false,
    unreadNotificationsCount: Int = 0,
    avatarUrl: String? = null,
    avatarFallbackLetter: String? = null,
    showShorts: Boolean = true,
    showLive: Boolean = false,
    accessiblePlayerControls: Boolean = false,
    onPlayVideo: (videoUrl: String) -> Unit,
    onOpenChannel: (channelUrl: String) -> Unit,
    onClosePlayback: () -> Unit,
    onOpenPlaylist: (playlistUrl: String) -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isShorts = currentDestination.matchesRoute(ShortsRoute)
    val navigationTabs = visibleTopLevelTabs(showShorts, showLive)
    val isTopLevel = topLevelTabs.any { currentDestination.matchesRoute(it.route) }
    val drawsUnderStatusBar = currentDestination?.hasRoute<ChannelRoute>() == true ||
        currentDestination?.hasRoute<PlaylistRoute>() == true ||
        currentDestination?.hasRoute<PublicPlaylistRoute>() == true ||
        currentDestination?.hasRoute<PodcastRoute>() == true
    val inFloatingWindow by rememberIsInPipMode()
    // On Shorts the floating window shows the page itself: its tabs leave it.
    val showsNavigation = !(isShorts && inFloatingWindow) && (
        isTopLevel ||
            currentDestination?.hasRoute<ChannelRoute>() == true ||
            currentDestination?.hasRoute<TwitchChannelRoute>() == true ||
            currentDestination?.hasRoute<PlaylistRoute>() == true ||
            currentDestination?.hasRoute<PublicPlaylistRoute>() == true ||
            currentDestination?.hasRoute<PodcastRoute>() == true ||
            currentDestination?.hasRoute<SearchRoute>() == true ||
            currentDestination?.hasRoute<NotificationsRoute>() == true
    )
    var selectedTabRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var isPlayerFullscreen by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val appNavigationVisible = shouldShowAppNavigation(
        showsNavigation = showsNavigation,
        isPlayerFullscreen = isPlayerFullscreen,
        imeVisible = imeVisible,
    )
    var playerTransitionProgress by remember { mutableFloatStateOf(0f) }
    val playerHostState by playerHostController.state.collectAsStateWithLifecycle()
    val appChromeVisible = isAppChromeVisible(playerHostState.target, isPlayerFullscreen)
    val phoneChromeAlpha = playerPhoneChromeAlpha(
        hasVideo = playerHostState.videoUrl != null,
        playerTarget = playerHostState.target,
        isPlayerFullscreen = isPlayerFullscreen,
        transitionProgress = playerTransitionProgress,
    )
    LaunchedEffect(currentDestination) {
        topLevelTabs.firstOrNull { currentDestination.matchesRoute(it.route) }?.let {
            selectedTabRoute = it.route::class.qualifiedName
        }
    }
    val selectedTabRouteQualifiedName = selectedTabRoute
        ?: topLevelTabs.firstOrNull { currentDestination.matchesRoute(it.route) }
            ?.route
            ?.let { it::class.qualifiedName }

    val selectedTab = topLevelTabs.firstOrNull { it.route::class.qualifiedName == selectedTabRouteQualifiedName }
    var profileMenuVisible by rememberSaveable { mutableStateOf(false) }
    val topBarScroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    // A page reached from a tab scrolls the same bar away; a short page could not bring it back on return.
    LaunchedEffect(selectedTabRouteQualifiedName, currentDestination) { topBarScroll.state.heightOffset = 0f }

    val mediaController = rememberMediaController().value
    val snackbarHostState = remember { SnackbarHostState() }
    CompositionLocalProvider(
        LocalMediaController provides mediaController,
        LocalAppSnackbarHost provides snackbarHostState,
        LocalVideoOpenOrigin provides remember { VideoOpenOrigin() },
        LocalTopBarExtras provides remember { TopBarExtras() },
        LocalPlayOnTv provides rememberPlayOnTv(navController, notificationsAvailable, playerHostController, mediaController),
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val tabletLayout =
                minOf(maxWidth, maxHeight) >= WIDE_NAVIGATION_THRESHOLD
            // Held upright, a tablet has no width to spare: its tabs stay at the bottom, like on a phone.
            val tabsOnTheSide = tabletLayout && maxWidth > maxHeight
            // On a wide window the reduced player floats in a corner: the page keeps its whole height.
            val miniPlayerHeight = if (!tabletLayout && playerHostState.target == PlayerHostTarget.Mini) 64.dp else 0.dp
            val onTabClick = { tab: TopLevelTab ->
                if (tabletLayout && playerHostState.target == PlayerHostTarget.Expanded) {
                    playerHostController.minimize()
                }
                navController.navigateTopLevel(tab.route, selectedTabRouteQualifiedName)
                selectedTabRoute = tab.route::class.qualifiedName
            }
            Row(modifier = Modifier.fillMaxSize()) {
                // On the side the tabs stay when the keyboard opens: nothing rides up with it.
                if (tabsOnTheSide && showsNavigation && !isPlayerFullscreen) {
                    AppSideRail(selectedTabRouteQualifiedName, onTabClick, tabs = navigationTabs)
                }
                Box(modifier = Modifier.weight(1f)) {
                    val showsTopBar = isTopLevel && !isShorts && (!tabletLayout || appChromeVisible)
                    Scaffold(
                        // Without its bar the connection would still take the first part of every scroll: a Short then rests off its page.
                        modifier = Modifier
                            .then(if (showsTopBar) Modifier.nestedScroll(topBarScroll.nestedScrollConnection) else Modifier)
                            .keyboardFocusUnlessCovered(playerHostState.target == PlayerHostTarget.Expanded),
                        contentWindowInsets = when {
                            isPlayerFullscreen -> WindowInsets(0)
                            // A channel, a playlist or a Short draws its picture under the status bar and keeps its own distance from it.
                            drawsUnderStatusBar || isShorts -> WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            else -> WindowInsets.systemBars
                        },
                        topBar = {
                            if (showsTopBar) {
                                AppTopBar(
                                    title = selectedTab?.let { stringResource(it.labelRes) }.orEmpty(),
                                    onOpenSearch = onOpenSearch,
                                    onOpenProfileMenu = { profileMenuVisible = true },
                                    unreadNotificationsCount = unreadNotificationsCount,
                                    avatarUrl = avatarUrl,
                                    avatarFallbackLetter = avatarFallbackLetter,
                                    scrollBehavior = topBarScroll,
                                    brand = selectedTab?.route == HomeRoute,
                                    modifier = if (tabletLayout) Modifier else Modifier.playerChrome(phoneChromeAlpha),
                                )
                            }
                        },
                        bottomBar = {
                            if (!tabsOnTheSide && appNavigationVisible) {
                                AppBottomBar(
                                    selectedTabRouteQualifiedName = selectedTabRouteQualifiedName,
                                    onTabClick = onTabClick,
                                    tabs = navigationTabs,
                                    onPicture = isShorts,
                                    modifier = Modifier.playerChrome(phoneChromeAlpha),
                                )
                            }
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = miniPlayerHeight)) },
                    ) { padding ->
                        content(
                            Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .consumeWindowInsets(padding)
                                .padding(bottom = miniPlayerHeight),
                        )
                    }
                    PlayerHost(
                        controller = playerHostController,
                        reserveNavigationBarInset = !imeVisible || !showsNavigation || isPlayerFullscreen,
                        bottomBarHeightDp = if (
                            !tabsOnTheSide && appNavigationVisible
                        ) {
                            APP_BOTTOM_BAR_HEIGHT.value
                        } else {
                            0f
                        },
                        isFullscreen = isPlayerFullscreen,
                        onFullscreenChange = { isPlayerFullscreen = it },
                        mediaController = mediaController,
                        accessibleControlsEnabled = accessiblePlayerControls,
                        onOpenChannel = onOpenChannel,
                        onOpenPlaylist = onOpenPlaylist,
                        onOpenAccounts = onOpenAccounts,
                        onOpenLinkedAccounts = onOpenLinkedAccounts,
                        onClosePlayback = onClosePlayback,
                        onTransitionProgressChange = { progress ->
                            if (shouldReportPlayerProgress(playerTransitionProgress, progress)) {
                                playerTransitionProgress = progress
                            }
                        },
                        content = {},
                    )
                    if (profileMenuVisible) {
                        ProfileMenuSheet(
                            avatarUrl = avatarUrl,
                            avatarFallbackLetter = avatarFallbackLetter,
                            signedIn = notificationsAvailable,
                            unreadNotificationsCount = unreadNotificationsCount,
                            onOpenProfile = onOpenProfile,
                            onOpenNotifications = onOpenNotifications,
                            onOpenRemote = onOpenRemote,
                            onOpenSettings = onOpenSettings,
                            onDismiss = { profileMenuVisible = false },
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.playerChrome(alpha: Float): Modifier =
    graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) }
        .then(if (alpha <= 0f) Modifier.clearAndSetSemantics { } else Modifier)

internal fun isAppChromeVisible(
    playerTarget: PlayerHostTarget,
    isPlayerFullscreen: Boolean,
): Boolean = playerTarget != PlayerHostTarget.Expanded && !isPlayerFullscreen

internal fun shouldShowAppNavigation(
    showsNavigation: Boolean,
    isPlayerFullscreen: Boolean,
    imeVisible: Boolean,
): Boolean = showsNavigation && !isPlayerFullscreen && !imeVisible

internal fun playerPhoneChromeAlpha(
    hasVideo: Boolean,
    playerTarget: PlayerHostTarget,
    isPlayerFullscreen: Boolean,
    transitionProgress: Float,
): Float = when {
    isPlayerFullscreen -> 0f
    hasVideo && playerTarget != PlayerHostTarget.Embedded -> transitionProgress.coerceIn(0f, 1f)
    isAppChromeVisible(playerTarget, false) -> 1f
    else -> 0f
}

internal fun NavHostController.navigateTopLevel(
    route: Any,
    activeTabRouteQualifiedName: String?,
) {
    val currentDestination = currentDestination
    if (currentDestination.matchesRoute(route)) return

    val isSameTab = activeTabRouteQualifiedName == route::class.qualifiedName
    if (isSameTab && popBackStack(route = route, inclusive = false, saveState = true)) return

    if (currentDestination?.hasRoute<SearchRoute>() == true) {
        popBackStack()
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// What the video page covers cannot take the keyboard focus: Space or Enter would act on something nobody sees.
private fun Modifier.keyboardFocusUnlessCovered(covered: Boolean): Modifier =
    focusProperties { onEnter = { if (covered) cancelFocusChange() } }.focusGroup()
