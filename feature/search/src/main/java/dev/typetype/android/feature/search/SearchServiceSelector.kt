package dev.typetype.android.feature.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.R
import dev.typetype.android.core.ui.components.PluginServiceMark
import dev.typetype.android.core.ui.services.BuiltInServices
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space

private val TWITCH_PURPLE = Color(0xFF9146FF)
private val MARK_SIZE = 40.dp

/** Where the search looks, always under the field: the marks of the services, the chosen one opened on its name. */
@Composable
internal fun SearchServiceSelector(
    state: SearchState,
    onServiceSelect: (Int) -> Unit,
    onTwitchSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = Space.edge),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        BuiltInServices.forEach { service ->
            val selected = !state.onTwitch && state.service == service.id
            ServicePill(stringResource(service.labelRes), selected, { onServiceSelect(service.id) }) {
                BrandMark(service.iconRes, service.brandColor, selected)
            }
        }
        if (state.twitchAvailable) {
            ServicePill(stringResource(R.string.service_twitch), state.onTwitch, onTwitchSelect) {
                BrandMark(R.drawable.ic_service_twitch, TWITCH_PURPLE, state.onTwitch)
            }
        }
        state.pluginServices.forEach { service ->
            val selected = !state.onTwitch && state.service == service.serviceId
            ServicePill(service.name, selected, { onServiceSelect(service.serviceId) }) {
                Box(
                    modifier = Modifier.size(MARK_SIZE).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    PluginServiceMark(service.iconUrl, Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ServicePill(name: String, selected: Boolean, onClick: () -> Unit, mark: @Composable () -> Unit) {
    val intoView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) intoView.bringIntoView() }
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.surfaceContainerHighest else colors.surfaceContainerHigh.copy(alpha = 0f),
        animationSpec = Motion.fade(),
        label = "service",
    )
    Box(
        modifier = Modifier
            .bringIntoViewRequester(intoView)
            .height(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.height(MARK_SIZE).clip(CircleShape).background(background).clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            mark()
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(Motion.fade()) + expandHorizontally(Motion.quick()),
                exit = fadeOut(Motion.fade()) + shrinkHorizontally(Motion.quick()),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(start = Space.sm, end = Space.lg),
                )
            }
        }
    }
}

@Composable
private fun BrandMark(iconRes: Int, brandColor: Color, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) brandColor else colors.surfaceContainerHigh, Motion.fade(), label = "brand")
    val tint by animateColorAsState(if (selected) Color.White else colors.onSurfaceVariant, Motion.fade(), label = "mark")
    Box(Modifier.size(MARK_SIZE).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun searchServiceName(state: SearchState): String? = if (state.onTwitch) {
    stringResource(R.string.service_twitch)
} else {
    BuiltInServices.firstOrNull { it.id == state.service }?.let { stringResource(it.labelRes) }
        ?: state.pluginServices.firstOrNull { it.serviceId == state.service }?.name
}
