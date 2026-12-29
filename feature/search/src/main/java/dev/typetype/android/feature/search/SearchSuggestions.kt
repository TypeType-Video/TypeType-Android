package dev.typetype.android.feature.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

@Composable
internal fun SuggestionsAndHistory(
    query: String,
    suggestions: List<String>,
    history: List<String>,
    onSuggestionClick: (String) -> Unit,
    onSuggestionFill: (String) -> Unit,
    onHistoryClick: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val trimmed = query.trim()
    val showSuggestions = trimmed.isNotEmpty() && suggestions.isNotEmpty()
    // The server keeps every search, repeats included; a person only needs each one once, and only the latest few.
    val recent = remember(history) { history.distinctBy { it.trim().lowercase() }.take(RECENT_SEARCHES) }
    val showHistory = trimmed.isEmpty() && recent.isNotEmpty()

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.lg)) {
        if (showSuggestions) {
            items(suggestions.distinct(), key = { "sug-$it" }) { term ->
                SuggestionRow(term, Icons.Filled.Search, { onSuggestionClick(term) }, { onSuggestionFill(term) })
            }
        }
        if (showHistory) {
            item(key = "history-header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = Space.edge, end = Space.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.search_recent_searches),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                    val clearAll = stringResource(R.string.search_clear_all)
                    TextButton(onClick = onClearHistory, modifier = Modifier.semantics { contentDescription = clearAll }) {
                        Text(stringResource(R.string.search_history_clear), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(recent, key = { "hist-$it" }) { term ->
                SuggestionRow(term, Icons.Filled.History, { onHistoryClick(term) }, { onSuggestionFill(term) })
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    term: String,
    icon: ImageVector,
    onClick: () -> Unit,
    onFill: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(start = Space.edge, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = term,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onFill) {
            Icon(
                imageVector = Icons.Filled.NorthWest,
                contentDescription = stringResource(R.string.search_suggestion_fill, term),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val RECENT_SEARCHES = 8
