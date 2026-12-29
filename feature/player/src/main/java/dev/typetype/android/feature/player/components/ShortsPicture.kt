package dev.typetype.android.feature.player.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private const val SHORT_SHAPE = 9f / 16f

/** Past a tenth of the picture lost, filling the page cuts what the creator wrote along the edges. */
internal const val SHORTS_CROP_LIMIT = 0.1f

/** The share of an upright picture that a page of this size cuts when the picture fills it. */
internal fun shortsCropLoss(pageWidth: Int, pageHeight: Int): Float {
    if (pageWidth <= 0 || pageHeight <= 0) return 0f
    val page = pageWidth.toFloat() / pageHeight
    return 1f - minOf(page, SHORT_SHAPE) / maxOf(page, SHORT_SHAPE)
}

/** The whole page while filling it cuts little; otherwise the largest upright frame the page holds. */
internal fun shortsPictureSize(pageWidth: Int, pageHeight: Int): IntSize = when {
    shortsCropLoss(pageWidth, pageHeight) <= SHORTS_CROP_LIMIT -> IntSize(pageWidth, pageHeight)
    pageWidth.toFloat() / pageHeight > SHORT_SHAPE -> IntSize((pageHeight * SHORT_SHAPE).roundToInt(), pageHeight)
    else -> IntSize(pageWidth, (pageWidth / SHORT_SHAPE).roundToInt())
}

/** Takes the page and gives its content the frame of [shortsPictureSize], centred. */
fun Modifier.shortsPicture(): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val picture = shortsPictureSize(constraints.maxWidth, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(picture.width, picture.height))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place((constraints.maxWidth - picture.width) / 2, (constraints.maxHeight - picture.height) / 2)
    }
}
