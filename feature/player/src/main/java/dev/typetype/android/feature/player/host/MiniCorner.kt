package dev.typetype.android.feature.player.host

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * On a wide window the reduced player is a card in the end corner instead of a bar across the whole width. The box
 * narrows towards the corner as it comes down; the page inside keeps the width it was laid out with, so nothing is
 * rearranged on the way and the video lands on the card's own start edge.
 */
data class MiniCorner(val pageWidthPx: Int, val widthPx: Int, val edgePx: Int, val radiusPx: Float) {
    fun widthAt(progress: Float, fullWidth: Int): Int =
        (fullWidth + (widthPx.coerceAtMost(fullWidth) - fullWidth) * progress).roundToInt().coerceAtLeast(1)

    fun startAt(progress: Float, fullWidth: Int): Int =
        ((fullWidth - widthPx.coerceAtMost(fullWidth) - edgePx).coerceAtLeast(0) * progress).roundToInt()
}

internal fun Modifier.keepPageWidth(corner: MiniCorner): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = corner.pageWidthPx, maxWidth = corner.pageWidthPx))
    layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(0, 0) }
}

internal fun Modifier.roundedTowardsCorner(corner: MiniCorner, progress: () -> Float): Modifier = graphicsLayer {
    val rounding = corner.radiusPx * progress()
    clip = rounding > 0f
    shape = RoundedCornerShape(rounding)
}

// A hairline so the card stays readable over the pictures it floats on.
internal fun DrawScope.drawCardEdge(corner: MiniCorner, color: Color, progress: Float) {
    val rounding = corner.radiusPx * progress
    drawRoundRect(
        color = color.copy(alpha = color.alpha * progress),
        cornerRadius = CornerRadius(rounding, rounding),
        style = Stroke(width = 2.dp.toPx()),
    )
}
