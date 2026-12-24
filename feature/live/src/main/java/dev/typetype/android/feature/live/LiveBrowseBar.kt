package dev.typetype.android.feature.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.ProfileAvatar
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.twitch.TwitchChannel

/** Names the lives of Twitch and holds the two things asked for now and then: finding a channel, narrowing the list. */
@Composable
internal fun LiveSectionHeader(
    title: String,
    searchOpen: Boolean,
    filterCount: Int,
    onToggleSearch: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onToggleSearch) {
            Icon(
                // Not the loupe of the bar above, which searches videos everywhere: this one finds a channel.
                imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.PersonSearch,
                contentDescription = stringResource(if (searchOpen) R.string.live_search_close else R.string.live_search_channels),
            )
        }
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

/** Asked for with the loupe: it takes the keyboard as it appears. */
@Composable
internal fun LiveSearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text(stringResource(R.string.live_search_channels)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onQuery(query) }),
    )
}

@Composable
internal fun LiveChannelRow(channel: TwitchChannel, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(
            imageUrl = channel.avatarUrl,
            fallbackLetter = channel.displayName.take(1),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        Column {
            Text(channel.displayName, style = MaterialTheme.typography.titleSmall)
            if (channel.live != null) {
                Text(
                    text = stringResource(R.string.live_channel_live_now),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
