package dev.typetype.android.feature.settings.storage

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle
import dev.typetype.android.domain.download.DownloadFailure
import dev.typetype.android.domain.download.DownloadItem
import dev.typetype.android.domain.download.DownloadMediaMode
import dev.typetype.android.domain.download.DownloadStage
import dev.typetype.android.domain.download.DownloadStatus

/**
 * One download. A finished one is a file to play: the whole line plays it and the round button says so. One still
 * coming shows how far it is; one that failed says why and offers to try again.
 */
@Composable
fun StorageDownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ready = item.status == DownloadStatus.Successful
    val coming = item.status == DownloadStatus.Pending || item.status == DownloadStatus.Running
    val failed = item.status == DownloadStatus.Failed
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = ready, role = Role.Button, onClickLabel = stringResource(R.string.downloads_play), onClick = onOpen)
            .padding(start = Space.edge, end = Space.xs, top = Space.md, bottom = Space.md),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DownloadBadge(
            icon = when {
                ready -> Icons.Filled.PlayArrow
                failed -> Icons.Outlined.ErrorOutline
                else -> Icons.Outlined.Download
            },
            filled = ready,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.contentTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (ready) item.fileFacts() else item.statusLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (coming) {
                val percent = item.progressPercent
                if (percent == null) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = Space.xs))
                } else {
                    LinearProgressIndicator(
                        progress = { percent.coerceIn(0, 100) / 100f },
                        modifier = Modifier.fillMaxWidth().padding(top = Space.xs),
                    )
                }
            }
        }
        when {
            coming -> RowAction(Icons.Filled.Close, R.string.download_action_cancel, onCancel)
            ready -> RowAction(Icons.Outlined.Delete, R.string.download_action_remove, onRemove)
            else -> {
                RowAction(Icons.Filled.Refresh, R.string.download_action_retry, onRetry)
                RowAction(Icons.Outlined.Delete, R.string.download_action_remove, onRemove)
            }
        }
    }
}

@Composable
private fun DownloadBadge(icon: ImageVector, filled: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun RowAction(icon: ImageVector, label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "720p · 184 MB": what the file is and what it takes on the device. */
@Composable
private fun DownloadItem.fileFacts(): String {
    val context = LocalContext.current
    val kind = when (selection.mode) {
        DownloadMediaMode.Audio -> stringResource(R.string.download_item_audio_only)
        DownloadMediaMode.Video -> stringResource(R.string.downloads_quality, requireNotNull(selection.maxHeight))
    }
    return listOfNotNull(kind, sizeBytes?.let { Formatter.formatShortFileSize(context, it) }).joinToString(" · ")
}

@Composable
private fun DownloadItem.statusLabel(): String = when (status) {
    DownloadStatus.Pending -> stringResource(R.string.download_status_pending)
    DownloadStatus.Successful -> stringResource(R.string.download_status_successful)
    DownloadStatus.Cancelled -> stringResource(R.string.download_status_cancelled)
    DownloadStatus.Failed -> failure.failureLabel()
    DownloadStatus.Running -> when (stage) {
        DownloadStage.Downloading -> progressPercent?.let {
            stringResource(R.string.download_status_running_percent, it)
        } ?: stringResource(R.string.download_status_running)
        DownloadStage.Finalizing -> stringResource(R.string.download_status_finalizing)
        DownloadStage.Preparing, null -> stringResource(R.string.download_status_preparing)
    }
}

@Composable
private fun DownloadFailure?.failureLabel(): String = when (this) {
    DownloadFailure.Authentication -> stringResource(R.string.download_failure_authentication)
    DownloadFailure.InsufficientStorage -> stringResource(R.string.download_failure_storage)
    DownloadFailure.Network -> stringResource(R.string.download_failure_network)
    DownloadFailure.Rejected -> stringResource(R.string.download_failure_rejected)
    DownloadFailure.ServerUnavailable -> stringResource(R.string.download_failure_server)
    DownloadFailure.TimedOut -> stringResource(R.string.download_failure_timeout)
    DownloadFailure.Unknown, null -> stringResource(R.string.download_status_failed)
}
