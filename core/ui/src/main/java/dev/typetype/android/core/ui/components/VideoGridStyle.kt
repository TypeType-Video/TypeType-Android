package dev.typetype.android.core.ui.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import dev.typetype.android.core.ui.theme.LargeVideoCellMinWidth
import dev.typetype.android.core.ui.theme.LocalTypeTypeAppearance
import dev.typetype.android.core.ui.theme.RowCellMinWidth
import dev.typetype.android.core.ui.theme.VideoCellMinWidth
import dev.typetype.android.core.ui.util.windowWidthDp
import dev.typetype.android.domain.preferences.ThumbnailSize

/** How a page lays out its videos, after the width of the window and the size chosen in Settings. */
@Immutable
data class VideoGridStyle(val minCellWidth: Dp, val shape: Shape) {
    enum class Shape { Lines, FirstLarge, AllLarge }

    val cells: GridCells get() = GridCells.Adaptive(minCellWidth)

    /** [leads] marks the video that opens the page, or its day. */
    fun format(leads: Boolean = false): VideoCardFormat = when (shape) {
        Shape.Lines -> VideoCardFormat.Row
        Shape.FirstLarge -> if (leads) VideoCardFormat.Large else VideoCardFormat.Row
        Shape.AllLarge -> VideoCardFormat.Large
    }
}

/** A [ranking] reads as numbered lines unless large pictures were asked for. */
@Composable
fun videoGridStyle(ranking: Boolean = false): VideoGridStyle =
    videoGridStyle(LocalTypeTypeAppearance.current.thumbnailSize, wide = windowWidthDp() >= WIDE_WINDOW_DP, ranking)

internal fun videoGridStyle(size: ThumbnailSize, wide: Boolean, ranking: Boolean): VideoGridStyle = when {
    size == ThumbnailSize.Large -> VideoGridStyle(LargeVideoCellMinWidth, VideoGridStyle.Shape.AllLarge)
    size == ThumbnailSize.Small || ranking -> VideoGridStyle(RowCellMinWidth, VideoGridStyle.Shape.Lines)
    wide -> VideoGridStyle(VideoCellMinWidth, VideoGridStyle.Shape.AllLarge)
    else -> VideoGridStyle(RowCellMinWidth, VideoGridStyle.Shape.FirstLarge)
}

private const val WIDE_WINDOW_DP = 600
