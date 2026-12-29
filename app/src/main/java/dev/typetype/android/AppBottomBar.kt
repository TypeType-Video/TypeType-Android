package dev.typetype.android

import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.typetype.android.core.ui.theme.Motion
import dev.typetype.android.core.ui.theme.Space
import kotlin.math.roundToInt

internal val APP_BOTTOM_BAR_HEIGHT = 64.dp
private val LABEL_MAX_HEIGHT = 16.dp

/**
 * Icons at fixed places, and one label: the name of the current tab, which slides under its icon.
 * A single label always fits, in any language and at any text size.
 */
@Composable
internal fun AppBottomBar(
    selectedTabRouteQualifiedName: String?,
    onTabClick: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<TopLevelTab> = topLevelTabs,
    onPicture: Boolean = false,
) {
    // Under a Short the bar joins the black frame of the picture: nothing coloured competes with it.
    val bar by animateColorAsState(if (onPicture) Color.Black else MaterialTheme.colorScheme.background, Motion.fade(), label = "bar")
    val chosen = if (onPicture) Color.White else MaterialTheme.colorScheme.primary
    val idle = if (onPicture) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pill = if (onPicture) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val selectedIndex = tabs.indexOfFirst { it.route::class.qualifiedName == selectedTabRouteQualifiedName }
    val labelCenter by animateFloatAsState(
        targetValue = (selectedIndex.coerceAtLeast(0) + 0.5f) / tabs.size.coerceAtLeast(1),
        animationSpec = Motion.quick(),
        label = "tab-label",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bar)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(APP_BOTTOM_BAR_HEIGHT)
            .testTag(APP_BOTTOM_NAVIGATION_TAG),
    ) {
        Row(Modifier.fillMaxSize().selectableGroup()) {
            tabs.forEachIndexed { index, tab ->
                val label = stringResource(tab.labelRes)
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // The pill that slides under the chosen tab is the answer to the touch: no grey square over it.
                        .selectable(selected, interactionSource = null, indication = null, role = Role.Tab) { onTabClick(tab) }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = Space.sm)
                            .width(56.dp)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (selected) pill else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null,
                            tint = if (selected) chosen else idle,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
        tabs.getOrNull(selectedIndex)?.let { tab ->
            val density = LocalDensity.current
            val style = MaterialTheme.typography.labelMedium
            val fontSize = with(density) { minOf(style.fontSize.toPx(), LABEL_MAX_HEIGHT.toPx() * 0.8f).toSp() }
            Text(
                text = stringResource(tab.labelRes),
                style = style.copy(fontSize = fontSize, lineHeight = with(density) { LABEL_MAX_HEIGHT.toSp() }),
                color = chosen,
                maxLines = 1,
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .layout { measurable, constraints ->
                        val edge = Space.sm.roundToPx()
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth - 2 * edge),
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            val centered = labelCenter * constraints.maxWidth - placeable.width / 2f
                            val x = centered.roundToInt().coerceIn(edge, constraints.maxWidth - edge - placeable.width)
                            placeable.place(x, constraints.maxHeight - placeable.height - Space.xs.roundToPx())
                        }
                    },
            )
        }
    }
}

internal const val APP_BOTTOM_NAVIGATION_TAG = "app-bottom-navigation"
