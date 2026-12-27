package dev.typetype.android.feature.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.search.SearchFilterOption

@OptIn(ExperimentalMaterial3Api::class)
/** Everything that narrows a search, in one sheet: what kind of result, then the service's own filters. */
@Composable
internal fun SearchFiltersSheet(
    state: SearchState,
    onContentSelect: (String?) -> Unit,
    onFilterToggle: (String, String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val contentOptions = state.contentOptions()
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Space.edge, end = Space.edge, bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.search_filters),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                if (state.activeFilterCount() > 0) {
                    TextButton(onClick = onReset) { Text(stringResource(R.string.search_filters_reset)) }
                }
            }
            if (contentOptions.isNotEmpty()) {
                FilterGroup(stringResource(R.string.search_content_type)) {
                    FilterChip(
                        selected = state.selectedContentFilter == null,
                        onClick = { onContentSelect(null) },
                        label = { Text(stringResource(R.string.search_filter_all)) },
                    )
                    contentOptions.forEach { option ->
                        FilterChip(
                            selected = state.selectedContentFilter == option.value,
                            onClick = { onContentSelect(option.value) },
                            label = { Text(searchFilterLabel(option.label)) },
                        )
                    }
                }
            }
            state.filterGroups.forEach { group ->
                FilterGroup(searchFilterLabel(group.label)) {
                    group.options.forEach { option ->
                        FilterChip(
                            selected = isSearchFilterSelected(group, option, state.selectedFilters),
                            onClick = { onFilterToggle(group.key, option.value) },
                            label = { Text(searchFilterLabel(option.label)) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(label: String, chips: @Composable FlowRowScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), content = chips)
    }
}

/** What is narrowing the results right now, each one removable in a touch; nothing is drawn when nothing narrows. */
@Composable
internal fun ActiveSearchFilters(
    state: SearchState,
    onContentSelect: (String?) -> Unit,
    onFilterToggle: (String, String) -> Unit,
) {
    val content = state.contentOptions().firstOrNull { it.value == state.selectedContentFilter }
    val options = activeSearchFilterOptions(state.filterGroups, state.selectedFilters)
    if (state.activeFilterCount() == 0) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Space.edge),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        content?.let { ActiveChip(searchFilterLabel(it.label)) { onContentSelect(null) } }
        options.forEach { option ->
            val group = state.filterGroups.first { option in it.options }
            ActiveChip(searchFilterLabel(option.label)) { onFilterToggle(group.key, option.value) }
        }
    }
}

@Composable
private fun ActiveChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.search_filter_remove, label))
        },
    )
}

internal fun SearchState.contentOptions(): List<SearchFilterOption> = contentFilters.filterNot {
    onTwitch || it.isDefault || prettifyFilterLabel(it.label).equals("all", ignoreCase = true)
}

/** Twitch and some services have nothing to narrow with: the button to the filters then goes away. */
internal fun SearchState.hasFilters(): Boolean = !onTwitch && (contentOptions().isNotEmpty() || filterGroups.isNotEmpty())

/** Twitch has no filters of its own; those of the other service wait untouched. */
internal fun SearchState.activeFilterCount(): Int = if (onTwitch) {
    0
} else {
    activeSearchFilterOptions(filterGroups, selectedFilters).size + if (selectedContentFilter != null) 1 else 0
}
