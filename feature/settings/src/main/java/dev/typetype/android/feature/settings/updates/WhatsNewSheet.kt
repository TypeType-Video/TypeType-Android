package dev.typetype.android.feature.settings.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.appupdate.WhatsNew
import kotlinx.coroutines.launch

@Composable
fun WhatsNewHost(viewModel: WhatsNewViewModel, canShow: Boolean) {
    val whatsNew by viewModel.whatsNew.collectAsStateWithLifecycle()
    val shown = whatsNew ?: return
    if (canShow) WhatsNewSheet(shown, onClose = viewModel::close)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatsNewSheet(whatsNew: WhatsNew, onClose: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    AppBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        WhatsNewContent(
            whatsNew = whatsNew,
            onSupport = { uriHandler.openUri(SUPPORT_URL) },
            onClose = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } },
        )
    }
}

@Composable
internal fun WhatsNewContent(whatsNew: WhatsNew, onSupport: () -> Unit, onClose: () -> Unit) {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val roomy = density.fontScale <= 1.3f && windowHeight >= 560.dp
    Column(Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xl, bottom = Space.xl)) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Space.edge),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                AppMark()
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(
                        stringResource(R.string.updates_whats_new),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.updates_installed_version, whatsNew.versionName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ReleaseNotesCard(whatsNew.notes, whatsNew.versionName)
            if (whatsNew.inviteSupport && !roomy) SupportInvite(onSupport, stacked = density.fontScale > 1.3f)
        }
        if (whatsNew.inviteSupport && roomy) {
            SupportInvite(onSupport, stacked = false, modifier = Modifier.padding(top = Space.edge))
        }
        Button(
            onClick = onClose,
            modifier = Modifier.padding(top = Space.md).fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.action_ok), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun SupportInvite(onSupport: () -> Unit, stacked: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(start = Space.lg, end = Space.md, top = Space.md, bottom = Space.md),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.whats_new_support_text),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (!stacked) SupportButton(onSupport)
            }
            if (stacked) SupportButton(onSupport, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SupportButton(onSupport: () -> Unit, modifier: Modifier = Modifier) {
    val openLabel = stringResource(R.string.whats_new_support_open)
    FilledTonalButton(
        onClick = onSupport,
        modifier = modifier.heightIn(min = 48.dp).semantics { onClick(label = openLabel, action = null) },
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) { Text(stringResource(R.string.whats_new_support_action)) }
}

private const val SUPPORT_URL = "https://github.com/sponsors/Priveetee"
