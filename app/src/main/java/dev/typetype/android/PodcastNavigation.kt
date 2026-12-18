package dev.typetype.android

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import dev.typetype.android.core.ui.navigation.ChannelRoute
import dev.typetype.android.core.ui.navigation.PodcastRoute
import dev.typetype.android.core.ui.navigation.PublicPlaylistRoute
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.domain.playback.PlaybackQueueRequest
import dev.typetype.android.domain.playback.toPlaybackQueueEntry
import dev.typetype.android.feature.channel.ChannelRoute as ChannelRouteScreen
import dev.typetype.android.feature.podcast.PodcastRoute as PodcastRouteScreen

internal fun NavGraphBuilder.channelAndPodcastDestinations(
    navController: NavHostController,
    playerHostController: PlayerHostController,
    onPlayVideo: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
) {
    composable<ChannelRoute> {
        ChannelRouteScreen(
            onNavigateBack = { navController.popBackStack() },
            onPlayVideo = onPlayVideo,
            onOpenPodcast = { podcastUrl ->
                navController.navigate(PodcastRoute(podcastUrl)) { launchSingleTop = true }
            },
            onOpenPlaylist = { playlistUrl ->
                navController.navigate(PublicPlaylistRoute(playlistUrl)) { launchSingleTop = true }
            },
        )
    }
    composable<PodcastRoute> {
        PodcastRouteScreen(
            onNavigateBack = { navController.popBackStack() },
            onPlayVideo = onPlayVideo,
            onPlayQueue = { title, episodes, shuffle ->
                val entries = episodes.map { it.toPlaybackQueueEntry() }
                playerHostController.openQueue(PlaybackQueueRequest(title, entries, shuffle))
            },
            onOpenChannel = onOpenChannel,
        )
    }
}
