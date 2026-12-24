package dev.typetype.android.feature.setup.addserver

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.core.ui.theme.contentTitle

private sealed interface Status {
    data object Quiet : Status
    data object Checking : Status
    data object NotFound : Status
    data class Found(val instance: FoundInstance) : Status
}

/** What the address typed so far leads to, said under the field while the person types. */
@Composable
internal fun InstanceStatus(state: AddServerState, modifier: Modifier = Modifier) {
    val status = when {
        state.found != null -> Status.Found(state.found)
        state.isChecking -> Status.Checking
        state.notFound -> Status.NotFound
        else -> Status.Quiet
    }
    val fade = Motion.fade<Float>()
    AnimatedContent(
        targetState = status,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
        label = "instance status",
    ) { shown ->
        when (shown) {
            Status.Quiet -> Spacer(Modifier.fillMaxWidth())
            Status.Checking -> Row(
                modifier = Modifier.padding(top = Space.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Note(stringResource(R.string.setup_checking))
            }
            Status.NotFound -> Note(stringResource(R.string.setup_not_found), Modifier.padding(top = Space.md))
            is Status.Found -> FoundRow(shown.instance)
        }
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FoundRow(instance: FoundInstance) {
    val spoken = stringResource(R.string.setup_found, instance.name)
    Row(
        modifier = Modifier.padding(top = Space.lg).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                text = instance.name,
                style = MaterialTheme.typography.contentTitle,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Note(
                listOfNotNull(
                    instance.tagline?.takeIf(String::isNotBlank),
                    stringResource(R.string.setup_server_version, instance.version),
                ).joinToString(" · "),
            )
        }
    }
}
