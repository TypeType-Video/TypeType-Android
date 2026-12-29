package dev.typetype.android.core.ui.remote

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.typetype.android.R
import dev.typetype.android.domain.remote.RemoteTv
import dev.typetype.android.domain.remote.RemoteTvScreen

/** What a TV is doing: the title it plays, or where it is in the app. */
@Composable
fun RemoteTv.stateText(): String = video?.title?.takeIf { it.isNotBlank() } ?: stringResource(screen.label())

@StringRes
fun RemoteTvScreen.label(): Int = when (this) {
    RemoteTvScreen.Home -> R.string.remote_screen_home
    RemoteTvScreen.Browse -> R.string.remote_screen_browse
    RemoteTvScreen.Search -> R.string.remote_screen_search
    RemoteTvScreen.Detail -> R.string.remote_screen_detail
    RemoteTvScreen.Player -> R.string.remote_screen_player
    RemoteTvScreen.Settings -> R.string.remote_screen_settings
    RemoteTvScreen.Screensaver -> R.string.remote_screen_screensaver
    RemoteTvScreen.Standby -> R.string.remote_screen_standby
}
