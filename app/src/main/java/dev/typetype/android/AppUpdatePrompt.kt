package dev.typetype.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.core.ui.player.PlayerHostController
import dev.typetype.android.core.ui.player.PlayerHostTarget
import dev.typetype.android.feature.settings.updates.AppUpdateHost
import dev.typetype.android.feature.settings.updates.AppUpdatesViewModel
import dev.typetype.android.feature.settings.updates.WhatsNewHost
import dev.typetype.android.feature.settings.updates.WhatsNewViewModel

// Neither window covers a video that fills the screen: both wait until the player is out of the way.
@Composable
internal fun AppUpdatePrompt(
    viewModel: AppUpdatesViewModel,
    whatsNewViewModel: WhatsNewViewModel,
    playerHostController: PlayerHostController,
) {
    val player by playerHostController.state.collectAsStateWithLifecycle()
    val whatsNew by whatsNewViewModel.whatsNew.collectAsStateWithLifecycle()
    val playerAway = player.target == PlayerHostTarget.Hidden || player.target == PlayerHostTarget.Mini
    WhatsNewHost(viewModel = whatsNewViewModel, canShow = playerAway)
    AppUpdateHost(viewModel = viewModel, canShow = playerAway && whatsNew == null)
}
