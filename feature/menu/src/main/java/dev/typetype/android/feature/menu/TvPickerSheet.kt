package dev.typetype.android.feature.menu

import dev.typetype.android.core.ui.theme.Space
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
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.domain.remote.RemoteTv

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TvPickerSheet(tvs: List<RemoteTv>, onChoose: (RemoteTv) -> Unit, onDismiss: () -> Unit) {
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
            tvs.forEach { tv ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onChoose(tv) }
                        .padding(horizontal = Space.xl, vertical = Space.lg),
                ) {
                    Icon(Icons.Outlined.Tv, contentDescription = null)
                    Spacer(Modifier.width(Space.lg))
                    Text(tv.name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
