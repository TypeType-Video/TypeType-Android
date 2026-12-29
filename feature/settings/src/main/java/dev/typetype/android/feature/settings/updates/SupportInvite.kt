package dev.typetype.android.feature.settings.updates

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.theme.Space

private enum class SupportPlace(
    @StringRes val shortName: Int,
    @StringRes val openLabel: Int,
    @DrawableRes val logo: Int,
    val url: String,
) {
    GITHUB(
        R.string.support_github,
        R.string.support_github_open,
        R.drawable.ic_support_github,
        "https://github.com/sponsors/Priveetee",
    ),
    KOFI(
        R.string.support_kofi,
        R.string.support_kofi_open,
        R.drawable.ic_support_kofi,
        "https://ko-fi.com/typetypevideo",
    ),
    LIBERAPAY(
        R.string.support_liberapay,
        R.string.support_liberapay_open,
        R.drawable.ic_support_liberapay,
        "https://liberapay.com/TypeType-Video",
    ),
}

@Composable
internal fun SupportInvite(onOpen: (String) -> Unit, stacked: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
        Text(
            stringResource(R.string.whats_new_support_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (stacked) {
            SupportPlace.entries.forEach { SupportButton(it, onOpen, Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                SupportPlace.entries.forEach { SupportButton(it, onOpen, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SupportButton(place: SupportPlace, onOpen: (String) -> Unit, modifier: Modifier) {
    val openLabel = stringResource(place.openLabel)
    Surface(
        onClick = { onOpen(place.url) },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.semantics {
            role = Role.Button
            contentDescription = openLabel
        },
    ) {
        Column(
            Modifier.heightIn(min = 72.dp).padding(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(place.logo), contentDescription = null, modifier = Modifier.size(28.dp))
            Text(stringResource(place.shortName), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
