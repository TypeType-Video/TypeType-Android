package dev.typetype.android.feature.library.playlist

import androidx.compose.animation.core.animate
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val TRACK_CONTENT_TYPE = "track"

/**
 * One row carried by a finger over a lazy list. It says which row moves and how far, and asks for a swap each time the
 * middle of that row enters a neighbour. The list is swapped at once, so the others slide out of the way as it passes.
 */
internal class PlaylistReorderState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val onLift: () -> Unit,
    private val onSwap: (movingKey: Any, overKey: Any) -> Unit,
    private val onDrop: (movingKey: Any) -> Unit,
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    // After a swap the list still reports the old place for one frame; comparing against it would swap straight back.
    private var awaitedIndex: Int? = null
    private var settling: Job? = null

    fun start(key: Any) {
        settling?.cancel()
        draggingKey = key
        offset = 0f
        awaitedIndex = null
        onLift()
    }

    fun drag(deltaY: Float) {
        val key = draggingKey ?: return
        offset += deltaY
        val layout = listState.layoutInfo
        val mine = layout.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        awaitedIndex?.let { awaited ->
            if (mine.index != awaited) return
            awaitedIndex = null
        }
        val top = mine.offset + offset
        val past = when {
            top < layout.viewportStartOffset -> top - layout.viewportStartOffset
            top + mine.size > layout.viewportEndOffset -> top + mine.size - layout.viewportEndOffset
            else -> 0f
        }
        if (past != 0f) offset += listState.dispatchRawDelta(past)
        val middle = mine.offset + offset + mine.size / 2f
        val over = layout.visibleItemsInfo.firstOrNull {
            it.key != key && it.contentType == TRACK_CONTENT_TYPE && middle > it.offset && middle < it.offset + it.size
        } ?: return
        // The list holds its scroll by the key of its first row; without this, moving that row would drag the list along.
        if (mine.index == listState.firstVisibleItemIndex || over.index == listState.firstVisibleItemIndex) {
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
        onSwap(key, over.key)
        offset += mine.offset - over.offset
        awaitedIndex = over.index
    }

    /** The row is let go: its new place is told at once, and it glides the last few pixels into it. */
    fun end() {
        val key = draggingKey ?: return
        onDrop(key)
        awaitedIndex = null
        settling = scope.launch {
            animate(initialValue = offset, targetValue = 0f) { value, _ -> offset = value }
            draggingKey = null
        }
    }
}
