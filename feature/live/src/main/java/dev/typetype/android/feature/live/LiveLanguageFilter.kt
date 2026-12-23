package dev.typetype.android.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.AppBottomSheet
import dev.typetype.android.domain.twitch.TWITCH_LANGUAGES
import dev.typetype.android.domain.twitch.TWITCH_LANGUAGE_OTHER
import java.util.Locale

@Composable
internal fun LiveLanguageFilter(languages: List<String>, onToggle: (String) -> Unit, onClear: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val names = rememberLanguageNames()
    val label = when (languages.size) {
        0 -> stringResource(R.string.live_languages_all)
        1 -> names.getValue(languages.single())
        else -> pluralStringResource(R.plurals.live_languages_count, languages.size, languages.size)
    }
    FilterChip(
        selected = languages.isNotEmpty(),
        onClick = { open = true },
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null) },
        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
    )
    if (open) LanguageSheet(languages, names, onToggle, onClear, onDismiss = { open = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSheet(
    languages: List<String>,
    names: Map<String, String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.live_languages_title),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(Modifier.fillMaxWidth()) {
            item(key = "all") {
                LanguageRow(stringResource(R.string.live_languages_all), checked = languages.isEmpty(), onToggle = { onClear() })
            }
            items(TWITCH_LANGUAGES, key = { it }) { code ->
                LanguageRow(names.getValue(code), checked = code in languages, onToggle = { onToggle(code) })
            }
        }
    }
}

@Composable
private fun LanguageRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label)
    }
}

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
