package dev.typetype.android.core.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp

/** Lets a row inside a padded list run to both edges of the screen; give the row that padding as its own content padding. */
fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val side = horizontal.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + side * 2, maxWidth = constraints.maxWidth + side * 2),
    )
    layout(placeable.width - side * 2, placeable.height) { placeable.place(-side, 0) }
}
