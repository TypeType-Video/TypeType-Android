package dev.typetype.android.feature.settings.updates

import dev.typetype.android.core.ui.theme.Space
import android.text.format.Formatter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.domain.appupdate.AppUpdateRelease

// Layout after the MicroG RE download sheet by Morphe:
// https://github.com/MorpheApp/MicroG-RE, Copyright (C) 2026 Morphe, Apache License 2.0.
@Composable
internal fun AppUpdateDownloadContent(release: AppUpdateRelease, state: AppUpdateUiState) {
    val opening = state.status == AppUpdateUiStatus.READY_TO_INSTALL
    val download = state.download ?: AppUpdateDownload(0, release.apkSizeBytes)
    val fraction = if (opening) 1f else download.fraction
    val shown by animateFloatAsState(fraction, label = "update-progress")
    val context = LocalContext.current
    Text(
        stringResource(if (opening) R.string.updates_verifying_title else R.string.updates_downloading_title),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.updates_installed_version, release.versionName),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Space.xs, bottom = Space.edge),
    )
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Space.edge), verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(
                    if (download.downloadedBytes == 0L && !opening) {
                        stringResource(R.string.updates_connecting)
                    } else {
                        stringResource(
                            R.string.updates_progress,
                            Formatter.formatShortFileSize(context, download.downloadedBytes),
                            Formatter.formatShortFileSize(context, download.totalBytes),
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.updates_percent, (fraction * 100).toInt()),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            WavyProgress(fraction = { shown })
            // The line is there from the start, so the sheet does not grow when the speed comes.
            Text(
                if (opening) "" else download.speedText(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 1,
            )
        }
    }
}

@Composable
private fun AppUpdateDownload.speedText(): String {
    val rate = bytesPerSecond?.takeIf { it > 0 } ?: return ""
    val speed = Formatter.formatShortFileSize(LocalContext.current, rate)
    val seconds = secondsLeft ?: return stringResource(R.string.updates_speed, speed)
    val left = if (seconds < 60) {
        val count = seconds.coerceAtLeast(1).toInt()
        pluralStringResource(R.plurals.updates_seconds_left, count, count)
    } else {
        val count = ((seconds + 59) / 60).toInt()
        pluralStringResource(R.plurals.updates_minutes_left, count, count)
    }
    return stringResource(R.string.updates_speed_left, speed, left)
}
