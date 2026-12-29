package dev.typetype.android.feature.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.remote.stateText
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.remote.RemoteTv

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvPickerSheet(tvs: List<RemoteTv>, onChoose: (RemoteTv) -> Unit, onDismiss: () -> Unit) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(bottom = Space.xl)) {
            Text(
                text = stringResource(R.string.remote_choose),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = Space.xl, vertical = Space.md),
            )
            tvs.forEach { tv -> TvRow(tv, onChoose) }
            if (tvs.isEmpty()) SoftText(stringResource(R.string.remote_none_title))
            SoftText(stringResource(R.string.remote_choose_help))
        }
    }
}

@Composable
private fun TvRow(tv: RemoteTv, onChoose: (RemoteTv) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onChoose(tv) }
            .padding(horizontal = Space.xl, vertical = Space.md),
    ) {
        Icon(Icons.Outlined.Tv, contentDescription = null)
        Spacer(Modifier.width(Space.lg))
        Column {
            Text(tv.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = tv.stateText(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SoftText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Space.xl, vertical = Space.md),
    )
}
