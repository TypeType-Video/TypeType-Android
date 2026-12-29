package dev.typetype.android.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val edge = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

// Each radius is the previous one plus Space.sm, so an image nests in a card and a card in a sheet.
object Radius {
    val image = 12.dp
    val card = 20.dp
    val sheet = 28.dp
}

// Two columns from 600 dp, the narrowest tablet held upright.
val VideoCellMinWidth = 264.dp

// A picture with its text beside it needs more room.
val RowCellMinWidth = 320.dp

val LargeVideoCellMinWidth = 400.dp

internal fun shapesFor(appearance: TypeTypeAppearance): Shapes = if (appearance.isManga) {
    Shapes(
        extraSmall = RoundedCornerShape(0.dp),
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(2.dp),
        large = RoundedCornerShape(2.dp),
        extraLarge = RoundedCornerShape(2.dp),
    )
} else {
    Shapes(
        extraSmall = RoundedCornerShape(Radius.image),
        small = RoundedCornerShape(Radius.image),
        medium = RoundedCornerShape(Radius.image),
        large = RoundedCornerShape(Radius.card),
        extraLarge = RoundedCornerShape(Radius.sheet),
    )
}
