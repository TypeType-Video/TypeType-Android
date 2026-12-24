package dev.typetype.android.feature.settings.updates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space

@Composable
internal fun WhatsNewNotes(notes: String, versionName: String) {
    val outline = remember(notes, versionName) {
        parseReleaseNotes(notes).dropRepeatedTitle(versionName).outline()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
        outline.intro.forEach { NotesBlock(it, first = true) }
        Column(verticalArrangement = Arrangement.spacedBy(if (outline.folds) 0.dp else Space.lg)) {
            outline.sections.forEach { if (outline.folds) FoldingSection(it) else FlatSection(it) }
        }
    }
}

@Composable
private fun FlatSection(section: ReleaseNotesSection) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        NotesBlock(ReleaseNotesBlock.Heading(section.title), first = true)
        section.blocks.forEach { NotesBlock(it, first = false) }
    }
}

@Composable
private fun FoldingSection(section: ReleaseNotesSection) {
    var open by rememberSaveable(section.title) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, Motion.quick(), label = "notes section")
    val state = stringResource(if (open) R.string.algo_expanded else R.string.algo_collapsed)
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button) { open = !open }
                .semantics { stateDescription = state }
                .heightIn(min = 48.dp)
                .padding(vertical = Space.sm),
        ) {
            Text(section.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(turn),
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(Motion.natural()) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.natural()) + fadeOut(Motion.fade()),
        ) {
            Column(Modifier.padding(bottom = Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                section.blocks.forEach { NotesBlock(it, first = false) }
            }
        }
    }
}
