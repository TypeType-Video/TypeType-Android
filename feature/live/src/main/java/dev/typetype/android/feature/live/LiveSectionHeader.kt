package dev.typetype.android.feature.live

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

/** Names the lives of Twitch and holds what narrows them. */
@Composable
internal fun LiveSectionHeader(
    title: String,
    filterCount: Int,
    onOpenFilters: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onOpenFilters) {
            Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = if (filterCount > 0) {
                    stringResource(R.string.live_filters_count, filterCount)
                } else {
                    stringResource(R.string.live_filters)
                },
                tint = if (filterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
