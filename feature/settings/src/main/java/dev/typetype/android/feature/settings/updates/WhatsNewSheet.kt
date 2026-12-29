package dev.typetype.android.feature.settings.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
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
            onSupport = uriHandler::openUri,
            onClose = { scope.launch { sheet.hide() }.invokeOnCompletion { onClose() } },
        )
    }
}

@Composable
internal fun WhatsNewContent(whatsNew: WhatsNew, onSupport: (String) -> Unit, onClose: () -> Unit) {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val roomy = density.fontScale <= 1.3f && windowHeight >= 560.dp
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xl, bottom = Space.xl)) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .fadeBelow(MaterialTheme.colorScheme.surface) { scroll.canScrollForward }
                .verticalScroll(scroll),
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
            WhatsNewNotes(whatsNew.notes, whatsNew.versionName)
            if (whatsNew.inviteSupport && !roomy) SupportInvite(onSupport, stacked = density.fontScale > 1.3f)
        }
        if (whatsNew.inviteSupport && roomy) {
            Column(Modifier.padding(top = Space.lg)) { SupportInvite(onSupport, stacked = false) }
        }
        Button(
            onClick = onClose,
            modifier = Modifier.padding(top = Space.md).fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.action_ok), style = MaterialTheme.typography.titleMedium) }
    }
}

private fun Modifier.fadeBelow(color: Color, visible: () -> Boolean): Modifier = drawWithContent {
    drawContent()
    if (!visible()) return@drawWithContent
    val top = size.height - 40.dp.toPx()
    drawRect(
        Brush.verticalGradient(listOf(color.copy(alpha = 0f), color), startY = top, endY = size.height),
        topLeft = Offset(0f, top),
    )
}
