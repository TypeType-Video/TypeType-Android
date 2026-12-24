package dev.typetype.android.feature.search

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.PluginServiceMark
import dev.typetype.android.domain.services.PluginService

@Immutable
private data class SearchService(
    val id: Int,
    val labelRes: Int,
    val iconRes: Int,
    val brandColor: Color,
)

private val SEARCH_SERVICES = listOf(
    SearchService(
        id = 0,
        labelRes = R.string.settings_default_service_youtube,
        iconRes = R.drawable.ic_service_youtube,
        brandColor = Color(0xFFFF0000),
    ),
    SearchService(
        id = 6,
        labelRes = R.string.settings_default_service_niconico,
        iconRes = R.drawable.ic_service_niconico,
        brandColor = Color(0xFF231815),
    ),
    SearchService(
        id = 5,
        labelRes = R.string.settings_default_service_bilibili,
        iconRes = R.drawable.ic_service_bilibili,
        brandColor = Color(0xFF00A1D6),
    ),
)

/** The services as chips, laid in the flow of the filter sheet. */
@Composable
internal fun SearchServiceSelector(
    service: Int,
    pluginServices: List<PluginService>,
    onServiceSelect: (Int) -> Unit,
) {
    SEARCH_SERVICES.forEach { candidate ->
        FilterChip(
            selected = service == candidate.id,
            onClick = { onServiceSelect(candidate.id) },
            leadingIcon = {
                Icon(
                    painter = painterResource(candidate.iconRes),
                    contentDescription = null,
                    tint = candidate.brandColor,
                    modifier = Modifier.size(18.dp),
                )
            },
            label = { Text(stringResource(candidate.labelRes)) },
        )
    }
    pluginServices.forEach { candidate ->
        FilterChip(
            selected = service == candidate.serviceId,
            onClick = { onServiceSelect(candidate.serviceId) },
            leadingIcon = {
                PluginServiceMark(
                    iconUrl = candidate.iconUrl,
                    modifier = Modifier.size(18.dp).clip(MaterialTheme.shapes.extraSmall),
                )
            },
            label = { Text(candidate.name) },
        )
    }
}

@Composable
internal fun searchServiceName(service: Int, pluginServices: List<PluginService>): String? =
    SEARCH_SERVICES.firstOrNull { it.id == service }?.let { stringResource(it.labelRes) }
        ?: pluginServices.firstOrNull { it.serviceId == service }?.name
