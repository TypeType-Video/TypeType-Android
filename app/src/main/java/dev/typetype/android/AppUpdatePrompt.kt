package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.settings.updates.AppUpdateHost
import dev.typetype.android.feature.settings.updates.AppUpdatesViewModel

// An update never covers a video that fills the screen: it waits until the player is out of the way.
@Composable
internal fun AppUpdatePrompt(viewModel: AppUpdatesViewModel, playerHostController: PlayerHostController) {
    val player by playerHostController.state.collectAsStateWithLifecycle()
    AppUpdateHost(
        viewModel = viewModel,
        canShow = player.target == PlayerHostTarget.Hidden || player.target == PlayerHostTarget.Mini,
    )
}
