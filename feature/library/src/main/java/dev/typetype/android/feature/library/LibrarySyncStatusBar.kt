package dev.typetype.android.feature.library

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.RequestIdRow

@Composable
fun LibrarySyncStatusBar(
    isRefreshing: Boolean,
    errorMessage: String?,
    requestId: String?,
    pendingWriteCount: Int,
    failedWriteCount: Int,
    onRetry: () -> Unit,
) {
    when {
        isRefreshing -> RefreshingStatus()
        failedWriteCount > 0 && errorMessage != null -> FailureStatus(errorMessage, requestId, onRetry)
        pendingWriteCount > 0 -> PendingWritesStatus(pendingWriteCount)
        errorMessage != null -> FailureStatus(errorMessage, requestId, onRetry)
    }
}

@Composable
private fun PendingWritesStatus(count: Int) {
    Text(
        text = pluralStringResource(R.plurals.library_changes_syncing, count, count),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = Space.lg, vertical = Space.sm),
    )
}

// A refresh is quiet: a thin line, no sentence that pushes the page down and back.
@Composable
private fun RefreshingStatus() {
    val description = stringResource(R.string.library_refreshing)
    LinearProgressIndicator(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = description
            },
    )
}

@Composable
private fun FailureStatus(errorMessage: String, requestId: String?, onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = Space.lg, end = Space.sm, top = Space.sm, bottom = Space.sm),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = errorMessage, style = MaterialTheme.typography.bodyMedium)
                requestId?.let { RequestIdRow(requestId = it) }
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.state_retry))
            }
        }
    }
}
