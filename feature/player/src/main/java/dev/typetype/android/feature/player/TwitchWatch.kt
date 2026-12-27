package dev.typetype.android.feature.player

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import dev.typetype.android.domain.stream.Stream
import dev.typetype.android.domain.twitch.TwitchTarget
import dev.typetype.android.domain.twitch.TwitchUrls
import dev.typetype.android.feature.player.livechat.LiveChatPanel
import dev.typetype.android.feature.player.livechat.TwitchVodChatPanel
import dev.typetype.android.feature.player.twitch.TwitchPlayerChrome
import dev.typetype.android.feature.player.twitch.rememberTwitchPlayerChrome

// A Twitch live or past broadcast is watched with its chat docked under the video (beside it on a wide screen); for a
// live the details above it shrink to what a live needs.
internal class TwitchWatch(val liveLogin: String?, val vod: Boolean) {
    // One chat for both orientations: turning the phone moves it as it is, with what it holds and what is being typed.
    @Composable
    fun dockedChat(videoUrl: String, stream: Stream, player: Player?): (@Composable (Modifier) -> Unit)? {
        val live = liveLogin != null
        if (!live && !vod) return null
        val currentPlayer by rememberUpdatedState(player)
        val channelUrl by rememberUpdatedState(stream.uploaderUrl)
        return remember(videoUrl, live) {
            movableContentOf { modifier: Modifier ->
                if (live) {
                    LiveChatPanel(videoUrl, modifier.navigationBarsPadding().imePadding(), docked = true)
                } else {
                    TwitchVodChatPanel(videoUrl, channelUrl, currentPlayer, modifier.navigationBarsPadding(), docked = true)
                }
            }
        }
    }

    @Composable
    fun chrome(videoUrl: String): TwitchPlayerChrome? =
        if (liveLogin != null || vod) rememberTwitchPlayerChrome(videoUrl, live = liveLogin != null) else null
}

internal fun twitchWatch(videoUrl: String, stream: Stream): TwitchWatch = when (val target = TwitchUrls.parse(videoUrl)) {
    is TwitchTarget.Live -> TwitchWatch(target.login.takeIf { stream.isLive }, vod = false)
    is TwitchTarget.Vod -> TwitchWatch(null, vod = true)
    else -> TwitchWatch(null, vod = false)
}
