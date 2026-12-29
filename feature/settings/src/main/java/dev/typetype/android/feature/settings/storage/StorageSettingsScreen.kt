package dev.typetype.android.feature.settings.storage

import android.text.format.Formatter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.EmptyState
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.download.DownloadItem
import dev.typetype.android.domain.download.DownloadStatus
import dev.typetype.android.feature.settings.SettingsDetailTopBar

@Composable
fun StorageSettingsRoute(
    onNavigateBack: () -> Unit,
    viewModel: StorageSettingsViewModel = hiltViewModel(),
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val actionFailed = stringResource(R.string.download_action_failed)
    val openFailed = stringResource(R.string.downloads_no_player)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(if (event == StorageEvent.OpenFailed) openFailed else actionFailed)
        }
    }
    StorageSettingsScreen(
        downloads = downloads,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onOpenDownload = viewModel::openDownload,
        onCancelDownload = viewModel::cancelDownload,
        onRetryDownload = viewModel::retryDownload,
        onRemoveDownload = viewModel::removeDownload,
    )
}

@Composable
fun StorageSettingsScreen(
    downloads: List<DownloadItem>,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onOpenDownload: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onRetryDownload: (String) -> Unit,
    onRemoveDownload: (String) -> Unit,
) {
    var removing by remember { mutableStateOf<DownloadItem?>(null) }
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                SettingsDetailTopBar(
                    title = stringResource(R.string.settings_storage_title),
                    onNavigateBack = onNavigateBack,
                )
                if (downloads.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.settings_storage_empty_downloads),
                        message = stringResource(R.string.downloads_empty_hint),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = Space.xl),
                        modifier = Modifier.weight(1f).widthIn(max = 840.dp).align(Alignment.CenterHorizontally),
                    ) {
                        item(key = "summary", contentType = "summary") { DownloadsSummary(downloads) }
                        items(downloads, key = { it.requestId }, contentType = { "download" }) { item ->
                            StorageDownloadRow(
                                item = item,
                                onOpen = { onOpenDownload(item.requestId) },
                                onCancel = { onCancelDownload(item.requestId) },
                                onRetry = { onRetryDownload(item.requestId) },
                                // A finished file is gone for good once removed: that one asks first.
                                onRemove = {
                                    if (item.status == DownloadStatus.Successful) removing = item else onRemoveDownload(item.requestId)
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.systemBars),
        )
    }
    removing?.let { item ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.downloads_remove_title)) },
            text = { Text(item.title) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveDownload(item.requestId)
                        removing = null
                    },
                ) { Text(stringResource(R.string.download_action_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text(stringResource(R.string.download_action_cancel)) }
            },
        )
    }
}

/** What is on the device and what it weighs, in one line: these are the files that play without a connection. */
@Composable
private fun DownloadsSummary(downloads: List<DownloadItem>) {
    val ready = downloads.filter { it.status == DownloadStatus.Successful }
    if (ready.isEmpty()) return
    val context = LocalContext.current
    val weight = ready.sumOf { it.sizeBytes ?: 0L }.takeIf { it > 0L }?.let { Formatter.formatShortFileSize(context, it) }
    Text(
        text = listOfNotNull(
            pluralStringResource(R.plurals.downloads_ready_count, ready.size, ready.size),
            weight,
            stringResource(R.string.downloads_offline),
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Space.edge, vertical = Space.sm),
    )
}
