package dev.typetype.android.feature.menu

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.domain.download.DownloadSelection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadSelectionSheet(
    isInFlight: Boolean,
    onSelect: (DownloadSelection) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.download_picker_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = Space.edge, vertical = Space.sm),
            )
            Text(
                text = stringResource(R.string.download_picker_explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Space.edge).padding(bottom = Space.md),
            )
            HorizontalDivider()
            Text(
                text = stringResource(R.string.download_picker_video_section),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = Space.edge, vertical = Space.md),
            )
            DownloadSelection.VideoHeights.reversed().forEach { height ->
                DownloadSelectionRow(
                    icon = Icons.Filled.PlayCircle,
                    title = stringResource(R.string.download_picker_video_quality, height),
                    subtitle = stringResource(R.string.download_picker_video_format),
                    enabled = !isInFlight,
                    onClick = { onSelect(DownloadSelection.video(height)) },
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = Space.xs))
            DownloadSelectionRow(
                icon = Icons.Filled.Audiotrack,
                title = stringResource(R.string.download_picker_audio_only),
                subtitle = stringResource(R.string.download_picker_audio_format),
                enabled = !isInFlight,
                onClick = { onSelect(DownloadSelection.Audio) },
            )
        }
    }
}

@Composable
private fun DownloadSelectionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Space.edge, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(Space.lg))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
