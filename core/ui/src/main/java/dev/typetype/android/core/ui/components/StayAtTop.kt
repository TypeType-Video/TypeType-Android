package dev.typetype.android.core.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Keeps a grid that stands at its top there when [firstKey] changes: lazy grids follow their first visible item, so a
 * video brought back by Undo would otherwise land out of sight above it. A DisposableEffect runs before the new list
 * is measured, which a LaunchedEffect does not.
 */
@Composable
fun LazyGridState.StayAtTop(firstKey: Any?) {
    DisposableEffect(firstKey) {
        if (!canScrollBackward) requestScrollToItem(0)
        onDispose {}
    }
}

@Composable
fun LazyListState.StayAtTop(firstKey: Any?) {
    DisposableEffect(firstKey) {
        if (!canScrollBackward) requestScrollToItem(0)
        onDispose {}
    }
}
