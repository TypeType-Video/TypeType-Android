package dev.typetype.android.feature.settings.updates

import dev.typetype.android.core.ui.theme.Space
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.TypeTypeSwitch
import dev.typetype.android.domain.appupdate.AppUpdateChannel
import dev.typetype.android.domain.appupdate.AppUpdateRelease

// Layout after the MicroG RE update sheet by Morphe:
// https://github.com/MorpheApp/MicroG-RE, Copyright (C) 2026 Morphe, Apache License 2.0.
@Composable
internal fun ColumnScope.AppUpdateAvailableContent(
    versionName: String,
    release: AppUpdateRelease,
    state: AppUpdateUiState,
    onIncludeBeta: (Boolean) -> Unit,
) {
    Header(failed = state.status == AppUpdateUiStatus.FAILED, beta = release.channel == AppUpdateChannel.GITHUB_BETA)
    if (state.status == AppUpdateUiStatus.FAILED || state.status == AppUpdateUiStatus.PERMISSION_REQUESTED) {
        Text(
            state.statusText(),
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.status == AppUpdateUiStatus.FAILED) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    VersionCard(versionName, release)
    if (release.releaseNotes.isNotBlank()) ReleaseNotes(release)
    IncludeBetaRow(included = state.channel == AppUpdateChannel.GITHUB_BETA, onIncludeBeta)
}

@Composable
private fun Header(failed: Boolean, beta: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
        AppMark()
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(
                stringResource(if (failed) R.string.updates_failed_title else R.string.updates_available_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.semantics { heading() },
            )
            if (beta) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(
                        stringResource(R.string.updates_beta_badge),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppMark() {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.errorContainer),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onErrorContainer),
            modifier = Modifier.size(56.dp),
        )
    }
}

@Composable
private fun VersionCard(versionName: String, release: AppUpdateRelease) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Space.edge)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        stringResource(R.string.updates_installed_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.updates_version_tag, versionName),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.updates_new_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.updates_version_tag, release.versionName),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            HorizontalDivider(Modifier.padding(top = Space.lg, bottom = Space.md), color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                stringResource(
                    R.string.updates_size,
                    Formatter.formatShortFileSize(LocalContext.current, release.apkSizeBytes),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IncludeBetaRow(included: Boolean, onIncludeBeta: (Boolean) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .toggleable(value = included, role = Role.Switch, onValueChange = onIncludeBeta)
                .heightIn(min = 56.dp)
                .padding(start = Space.lg, end = Space.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(
                stringResource(R.string.updates_include_beta),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TypeTypeSwitch(checked = included, onCheckedChange = null)
        }
    }
}
