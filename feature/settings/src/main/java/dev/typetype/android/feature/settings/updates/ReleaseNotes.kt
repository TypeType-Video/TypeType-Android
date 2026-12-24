package dev.typetype.android.feature.settings.updates

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.domain.appupdate.AppUpdateRelease

@Composable
internal fun ReleaseNotes(release: AppUpdateRelease) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(
            stringResource(R.string.updates_whats_new),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Space.xs),
        )
        ReleaseNotesCard(release.releaseNotes, release.versionName)
    }
}

@Composable
internal fun ReleaseNotesCard(notes: String, versionName: String) {
    val blocks = remember(notes, versionName) { parseReleaseNotes(notes).dropRepeatedTitle(versionName) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            blocks.forEachIndexed { index, block -> NotesBlock(block, first = index == 0) }
        }
    }
}

@Composable
internal fun NotesBlock(block: ReleaseNotesBlock, first: Boolean) {
    when (block) {
        is ReleaseNotesBlock.Heading -> Text(
            block.text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = if (first) 0.dp else Space.sm),
        )
        is ReleaseNotesBlock.Bullet -> Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
            Box(
                Modifier
                    .padding(top = Space.sm)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Text(block.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
        is ReleaseNotesBlock.Paragraph -> Text(
            block.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
