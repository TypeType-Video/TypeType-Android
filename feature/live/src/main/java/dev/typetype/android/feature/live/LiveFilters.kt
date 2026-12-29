package dev.typetype.android.feature.live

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.twitch.TWITCH_LANGUAGES
import dev.typetype.android.domain.twitch.TWITCH_LANGUAGE_OTHER
import java.util.Locale

/** Everything that narrows the lives, in one place: what is played or talked about, then the language spoken. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveFiltersSheet(
    state: LiveState,
    onSelectCategory: (String?) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onClearLanguages: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val names = rememberLanguageNames()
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
                    text = stringResource(R.string.live_filters),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                if (state.activeFilterCount() > 0) {
                    TextButton(onClick = onReset) { Text(stringResource(R.string.live_filters_reset)) }
                }
            }
            if (state.categories.isNotEmpty()) {
                FilterGroup(stringResource(R.string.live_filter_category)) {
                    FilterChip(
                        selected = state.category == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(stringResource(R.string.live_category_all)) },
                    )
                    state.categories.forEach { category ->
                        FilterChip(
                            selected = state.category == category.slug,
                            onClick = { onSelectCategory(category.slug) },
                            label = { Text(category.name) },
                        )
                    }
                }
            }
            FilterGroup(stringResource(R.string.live_languages_title)) {
                FilterChip(
                    selected = state.languages.isEmpty(),
                    onClick = onClearLanguages,
                    label = { Text(stringResource(R.string.live_languages_all)) },
                )
                // The chosen ones lead, so a choice made far down the list is seen without looking for it.
                (state.languages + (TWITCH_LANGUAGES - state.languages.toSet())).forEach { code ->
                    FilterChip(
                        selected = code in state.languages,
                        onClick = { onToggleLanguage(code) },
                        label = { Text(names.getValue(code)) },
                    )
                }
            }
        }
    }
}

/** What narrows the list right now, each removable where it is read. */
@Composable
internal fun ActiveLiveFilters(
    category: String?,
    languages: List<String>,
    onClearCategory: () -> Unit,
    onToggleLanguage: (String) -> Unit,
) {
    val names = rememberLanguageNames()
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.edge),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        if (category != null) ActiveChip(category, onClearCategory)
        languages.forEach { code -> ActiveChip(names.getValue(code)) { onToggleLanguage(code) } }
    }
}

@Composable
private fun ActiveChip(label: String, onRemove: () -> Unit) {
    val description = stringResource(R.string.live_filter_remove, label)
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize)) },
        modifier = Modifier.semantics { contentDescription = description },
    )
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

internal fun LiveState.categoryName(): String? = categories.firstOrNull { it.slug == category }?.name ?: category

internal fun LiveState.activeFilterCount(): Int = languages.size + if (category != null) 1 else 0

@Composable
private fun rememberLanguageNames(): Map<String, String> {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ENGLISH
    val other = stringResource(R.string.live_language_other)
    return remember(locale, other) { TWITCH_LANGUAGES.associateWith { languageName(it, locale, other) } }
}

internal fun languageName(code: String, locale: Locale, other: String): String {
    if (code == TWITCH_LANGUAGE_OTHER) return other
    val tag = if (code == "ASL") "ase" else code.replace('_', '-')
    val name = Locale.forLanguageTag(tag).getDisplayName(locale)
    return if (name.isBlank() || name.equals(tag, ignoreCase = true)) code else name.replaceFirstChar { it.titlecase(locale) }
}
