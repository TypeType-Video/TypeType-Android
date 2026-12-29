package dev.typetype.android.feature.settings.updates

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.domain.appupdate.AppUpdateChannel
import kotlinx.coroutines.launch

// The update window, its steps and its download view follow the design of the MicroG RE updater by Morphe:
// https://github.com/MorpheApp/MicroG-RE, Copyright (C) 2026 Morphe, Apache License 2.0.
@Composable
fun AppUpdateHost(viewModel: AppUpdatesViewModel, canShow: Boolean) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel) { viewModel.checkAtLaunch() }
    LaunchedEffect(viewModel, lifecycle, state.status) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.onAppInFront() }
    }
    if (!state.sheetOpen || !canShow) return
    AppUpdateSheet(
        versionName = viewModel.versionName,
        state = state,
        actions = AppUpdateSheetActions(
            onUpdate = viewModel::update,
            onIgnore = viewModel::ignore,
            onLater = viewModel::closeSheet,
            onCancel = viewModel::cancelDownload,
            onIncludeBeta = { included ->
                viewModel.selectChannel(if (included) AppUpdateChannel.GITHUB_BETA else AppUpdateChannel.GITHUB_STABLE)
            },
        ),
    )
}

internal data class AppUpdateSheetActions(
    val onUpdate: () -> Unit,
    val onIgnore: () -> Unit,
    val onLater: () -> Unit,
    val onCancel: () -> Unit,
    val onIncludeBeta: (Boolean) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppUpdateSheet(versionName: String, state: AppUpdateUiState, actions: AppUpdateSheetActions) {
    val downloading = state.status.isDownloading()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val leave: (() -> Unit) -> Unit = { then -> scope.launch { sheet.hide() }.invokeOnCompletion { then() } }
    AppBottomSheet(
        onDismissRequest = actions.onLater,
        sheetState = sheet,
        sheetGesturesEnabled = !downloading,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = if (downloading) null else ({ BottomSheetDefaults.DragHandle() }),
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !downloading,
            shouldDismissOnClickOutside = !downloading,
        ),
    ) {
        AppUpdateSheetContent(
            versionName = versionName,
            state = state,
            actions = actions.copy(
                onIgnore = { leave(actions.onIgnore) },
                onLater = { leave(actions.onLater) },
                onCancel = { leave(actions.onCancel) },
            ),
        )
    }
}

@Composable
internal fun AppUpdateSheetContent(versionName: String, state: AppUpdateUiState, actions: AppUpdateSheetActions) {
    val release = state.release ?: return
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(start = Space.xl, end = Space.xl, bottom = Space.xl, top = if (state.status.isDownloading()) 28.dp else 0.dp),
    ) {
        if (state.status.isDownloading()) {
            AppUpdateDownloadContent(release, state)
            OutlinedButton(
                onClick = actions.onCancel,
                modifier = Modifier.padding(top = Space.edge).fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.titleMedium) }
        } else {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.edge),
            ) { AppUpdateAvailableContent(versionName, release, state, actions.onIncludeBeta) }
            AvailableActions(state, actions)
        }
    }
}

@Composable
private fun ColumnScope.AvailableActions(state: AppUpdateUiState, actions: AppUpdateSheetActions) {
    Button(
        onClick = actions.onUpdate,
        enabled = !state.status.isChecking(),
        modifier = Modifier.padding(top = Space.edge).fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Text(
            stringResource(if (state.status == AppUpdateUiStatus.FAILED) R.string.updates_retry else R.string.updates_now),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    Row(Modifier.padding(top = Space.sm).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        val half = Modifier.weight(1f).heightIn(min = 48.dp)
        FilledTonalButton(
            onClick = actions.onIgnore,
            modifier = half,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Text(stringResource(R.string.updates_ignore)) }
        OutlinedButton(onClick = actions.onLater, modifier = half) { Text(stringResource(R.string.updates_later)) }
    }
}
