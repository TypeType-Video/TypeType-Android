package dev.typetype.android.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

@Composable
fun LazyPaginationFooter(
    continuationKey: Any?,
    isLoading: Boolean,
    hasError: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(Space.md),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading -> CircularProgressIndicator()
            // The next page is asked again only by a touch: a server that refuses is never asked in a loop.
            hasError -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                val offline = rememberOffline()
                RetryWhenBackOnline(offline, onLoadMore)
                if (offline) {
                    UnpluggedTv(hole = MaterialTheme.colorScheme.background, modifier = Modifier.size(40.dp))
                } else {
                    SnowTv(hole = MaterialTheme.colorScheme.background, modifier = Modifier.size(40.dp))
                }
                Text(
                    text = stringResource(R.string.state_more_failed),
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onLoadMore) { Text(stringResource(R.string.state_retry)) }
            }
            continuationKey != null -> LaunchedEffect(continuationKey) { onLoadMore() }
        }
    }
}
