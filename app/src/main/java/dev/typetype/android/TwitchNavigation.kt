package dev.typetype.android

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.LinkedAccountsRoute
import dev.typetype.android.core.ui.navigation.LiveRoute
import dev.typetype.android.core.ui.navigation.TwitchCategoryRoute
import dev.typetype.android.core.ui.navigation.TwitchChannelRoute
import dev.typetype.android.feature.live.LiveRouteScreen
import dev.typetype.android.feature.live.LiveViewModel
import dev.typetype.android.feature.live.TwitchCategoryRouteScreen
import dev.typetype.android.feature.live.TwitchCategoryViewModel
import dev.typetype.android.feature.live.TwitchChannelRouteScreen
import dev.typetype.android.feature.live.TwitchChannelViewModel

internal fun NavGraphBuilder.twitchDestinations(
    navController: NavHostController,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
) {
    composable<LiveRoute> {
        LiveRouteScreen(
            viewModel = hiltViewModel<LiveViewModel>(),
            onPlayVideo = onPlayVideo,
            onOpenChannel = onOpenChannel,
            onLinkTwitch = { navController.navigate(LinkedAccountsRoute) },
        )
    }
    composable<TwitchChannelRoute> {
        TwitchChannelRouteScreen(
            viewModel = hiltViewModel<TwitchChannelViewModel>(),
            onPlayVideo = onPlayVideo,
            onNavigateBack = { navController.popBackStack() },
        )
    }
    composable<TwitchCategoryRoute> {
        TwitchCategoryRouteScreen(
            viewModel = hiltViewModel<TwitchCategoryViewModel>(),
            onPlayVideo = onPlayVideo,
            onOpenChannel = onOpenChannel,
            onNavigateBack = { navController.popBackStack() },
        )
    }
}
