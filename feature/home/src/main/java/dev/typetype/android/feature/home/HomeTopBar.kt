package dev.typetype.android.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.services.BuiltInServices
import dev.typetype.android.core.ui.theme.Space
import dev.typetype.android.domain.preferences.HomeLayout
import dev.typetype.android.domain.services.PluginService

/** Beside the name of the page: the service the home shows, and the way to another one. */
@Composable
internal fun HomeServiceChoice(
    service: Int,
    plugins: List<PluginService>,
    onOpen: () -> Unit,
    onChoose: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val builtIn = BuiltInServices.firstOrNull { it.id == service }
    val name = builtIn?.let { stringResource(it.labelRes) } ?: plugins.firstOrNull { it.serviceId == service }?.name
    Box {
        Row(
            modifier = Modifier
                .padding(start = Space.xs)
                .clip(CircleShape)
                .clickable(onClickLabel = stringResource(R.string.home_service_change), role = Role.DropdownList) {
                    onOpen()
                    open = true
                }
                .heightIn(min = 48.dp)
                .padding(start = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val choose = { id: Int ->
                open = false
                if (id != service) onChoose(id)
            }
            BuiltInServices.forEach { option ->
                ServiceItem(stringResource(option.labelRes), option.id == service) { choose(option.id) }
            }
            plugins.forEach { plugin ->
                ServiceItem(plugin.name, plugin.serviceId == service) { choose(plugin.serviceId) }
            }
        }
    }
}

@Composable
private fun ServiceItem(name: String, chosen: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(name) },
        onClick = onClick,
        modifier = Modifier.semantics { selected = chosen },
        trailingIcon = {
            if (chosen) Icon(Icons.Filled.Check, contentDescription = null) else Box(Modifier.size(24.dp))
        },
    )
}

/** One button for the two layouts of the recommender home: it shows the one a touch would give. */
@Composable
internal fun HomeLayoutButton(layout: HomeLayout, onLayout: (HomeLayout) -> Unit) {
    val other = if (layout == HomeLayout.Rows) HomeLayout.Grid else HomeLayout.Rows
    val otherName = stringResource(if (other == HomeLayout.Grid) R.string.home_layout_grid else R.string.home_layout_rows)
    IconButton(onClick = { onLayout(other) }) {
        Icon(
            imageVector = if (other == HomeLayout.Grid) Icons.Outlined.GridView else Icons.Outlined.ViewDay,
            contentDescription = stringResource(R.string.home_layout_switch, otherName),
        )
    }
}
