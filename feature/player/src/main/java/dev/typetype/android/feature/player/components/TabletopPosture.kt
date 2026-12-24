package dev.typetype.android.feature.player.components

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import dev.typetype.android.core.ui.theme.Motion

/**
 * A foldable standing half open on a table: the picture stays above the fold and the controls sit under it.
 * [amount] goes from 0, the whole screen, to 1 as the hinge settles, so the picture slides up instead of jumping.
 */
internal class TabletopFold(val topPx: Int, val bottomPx: Int, val settled: Boolean, val amount: () -> Float)

@Composable
internal fun rememberTabletopFold(enabled: Boolean): TabletopFold? {
    val activity = LocalActivity.current
    if (!enabled || activity == null) return null
    val layout by remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
    }.collectAsStateWithLifecycle(initialValue = null)
    val fold = layout?.displayFeatures.orEmpty().filterIsInstance<FoldingFeature>().firstOrNull {
        it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL
    }
    var edges by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    if (fold != null) edges = fold.bounds.top to fold.bounds.bottom
    val amount = animateFloatAsState(if (fold != null) 1f else 0f, Motion.ample(), label = "tabletop")
    val (top, bottom) = edges ?: return null
    return TabletopFold(top, bottom, settled = fold != null) { amount.value }
}

internal fun Modifier.aboveFold(fold: TabletopFold?): Modifier = if (fold == null) {
    fillMaxSize()
} else {
    layout { measurable, constraints ->
        val folded = fold.topPx.coerceIn(1, constraints.maxHeight)
        val height = lerp(constraints.maxHeight, folded, fold.amount())
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
    }
}

internal fun Modifier.underFold(fold: TabletopFold?): Modifier = if (fold == null) {
    this
} else {
    layout { measurable, constraints ->
        val top = lerp(0, fold.bottomPx.coerceIn(0, constraints.maxHeight - 1), fold.amount())
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight - top))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, top) }
    }
}
