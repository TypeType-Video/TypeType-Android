package dev.typetype.android.core.ui.components

import dev.typetype.android.core.ui.theme.Space
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.typetype.android.R

@Composable
fun KomiStoreAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = Space.lg)) {
        Text(
            text = stringResource(R.string.third_party_notice_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.third_party_komi_store_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs),
        )
        Text(
            text = stringResource(R.string.third_party_komi_store_name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = Space.xs)
                .clickable(role = Role.Button) {
                    uriHandler.openUri(KOMI_STORE_URL)
                },
        )
    }
}

private const val KOMI_STORE_URL = "https://github.com/kurikomi-labs/komi-store"
