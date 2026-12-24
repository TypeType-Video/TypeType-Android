package dev.typetype.android

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space

internal val APP_SIDE_RAIL_WIDTH = 88.dp
private val RAIL_ITEM_HEIGHT = 64.dp

/**
 * The bottom bar stood on its side for a wide window: the same icons at fixed places, and the one label of the
 * current tab under its icon. In the middle of the edge, where a thumb holding a tablet rests.
 */
@Composable
internal fun AppSideRail(
    selectedTabRouteQualifiedName: String?,
    onTabClick: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<TopLevelTab> = topLevelTabs,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
            )
            .width(APP_SIDE_RAIL_WIDTH)
            .selectableGroup()
            .testTag(APP_SIDE_NAVIGATION_TAG),
        verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        tabs.forEach { tab ->
            val label = stringResource(tab.labelRes)
            val selected = tab.route::class.qualifiedName == selectedTabRouteQualifiedName
            val labelAlpha by animateFloatAsState(if (selected) 1f else 0f, Motion.fade(), label = "rail-label")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RAIL_ITEM_HEIGHT)
                    .selectable(selected, interactionSource = null, indication = null, role = Role.Tab) { onTabClick(tab) }
                    .semantics { contentDescription = label },
                verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.background,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(tab.iconRes),
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = labelAlpha }.clearAndSetSemantics { },
                )
            }
        }
    }
}

internal const val APP_SIDE_NAVIGATION_TAG = "app-side-navigation"
