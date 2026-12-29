package dev.typetype.android.feature.channel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.channel.ChannelSort

/**
 * The sections of a channel as tabs, with one button at the end for sorting and searching its videos. The same row
 * is drawn in the list and pinned over it, so both share the scroll position of the tabs.
 */
@Composable
internal fun ChannelSectionTabs(
    state: ChannelState,
    tabsScroll: ScrollState,
    filtersOpen: Boolean,
    onFiltersOpenChange: (Boolean) -> Unit,
    onAction: (ChannelAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = state.availableTabs()
    val sectionLabel = stringResource(R.string.channel_section)
    Row(
        modifier = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SecondaryScrollableTabRow(
            selectedTabIndex = tabs.indexOf(state.tab).coerceAtLeast(0),
            scrollState = tabsScroll,
            edgePadding = Space.xs,
            divider = {},
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.weight(1f).semantics { contentDescription = sectionLabel },
        ) {
            tabs.forEach { tab ->
                Tab(
                    selected = tab == state.tab,
                    onClick = { onAction(ChannelAction.OnSelectTab(tab)) },
                    text = { Text(stringResource(tab.labelResource())) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.tab == ChannelTab.Videos) {
            val filtering = filtersOpen || state.appliedSearch.isNotEmpty() || state.sort != ChannelSort.Latest
            IconButton(onClick = { onFiltersOpenChange(!filtersOpen) }, modifier = Modifier.padding(end = Space.sm)) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = stringResource(R.string.channel_filter_toggle),
                    tint = if (filtering) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Behind the button of the tabs: a search inside the channel, and the order of its videos while nothing is searched. */
@Composable
internal fun ChannelVideoFilters(state: ChannelState, onAction: (ChannelAction) -> Unit, onSubmitted: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        ChannelSearchField(
            query = state.searchInput,
            onQueryChange = { onAction(ChannelAction.OnSearchInputChanged(it)) },
            onSubmit = {
                onAction(ChannelAction.OnSubmitSearch)
                onSubmitted()
            },
            onClear = { onAction(ChannelAction.OnClearSearchInput) },
        )
        if (state.appliedSearch.isEmpty()) {
            val orderLabel = stringResource(R.string.channel_video_order)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).semantics { contentDescription = orderLabel },
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                ChannelSort.entries.forEach { sort ->
                    FilterChip(
                        selected = sort == state.sort,
                        onClick = { onAction(ChannelAction.OnSelectSort(sort)) },
                        label = { Text(stringResource(sort.labelResource())) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.channel_search_label)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.channel_search_clear))
                }
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                onSubmit()
            },
        ),
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun ChannelSearchSummary(query: String, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.channel_search_results_for, query),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClear) { Text(stringResource(R.string.channel_search_back_to_all)) }
    }
}

private fun ChannelTab.labelResource(): Int = when (this) {
    ChannelTab.Videos -> R.string.channel_tab_videos
    ChannelTab.Live -> R.string.channel_tab_live
    ChannelTab.Playlists -> R.string.channel_tab_playlists
    ChannelTab.Courses -> R.string.channel_tab_courses
    ChannelTab.Posts -> R.string.channel_tab_posts
}

private fun ChannelSort.labelResource(): Int = when (this) {
    ChannelSort.Latest -> R.string.channel_sort_newest
    ChannelSort.Popular -> R.string.channel_sort_popular
    ChannelSort.Oldest -> R.string.channel_sort_oldest
}
