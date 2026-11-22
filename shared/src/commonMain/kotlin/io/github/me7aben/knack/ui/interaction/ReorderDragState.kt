package io.github.me7aben.knack.ui.interaction

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * Tracks the item being dragged in a [androidx.compose.foundation.lazy.LazyColumn] and tells the
 * caller when it crosses the middle of a neighbour, so the list can swap them.
 */
internal class ReorderDragState(
    private val listState: LazyListState,
) {
    var draggingIndex by mutableStateOf<Int?>(null)
        private set

    private var initialOffset by mutableIntStateOf(0)
    private var draggedDelta by mutableFloatStateOf(0f)

    private val draggingItem: LazyListItemInfo?
        get() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == draggingIndex }

    /** Vertical translation to apply to the dragged item so it follows the pointer. */
    val draggingOffset: Float
        get() = draggingItem?.let { initialOffset + draggedDelta - it.offset } ?: 0f

    /** Starts a drag on the item under [pointer]; returns false if there is none. */
    fun start(pointer: Offset): Boolean {
        val item =
            listState.layoutInfo.visibleItemsInfo.firstOrNull {
                pointer.y.toInt() in it.offset..(it.offset + it.size)
            } ?: return false
        draggingIndex = item.index
        initialOffset = item.offset
        draggedDelta = 0f
        return true
    }

    /** Moves the dragged item by [deltaY]; calls [onMove] when it should swap places. */
    fun drag(
        deltaY: Float,
        onMove: (from: Int, to: Int) -> Unit,
    ) {
        draggedDelta += deltaY
        val current = draggingItem ?: return
        val middle = current.offset + draggingOffset + current.size / 2f
        val target =
            listState.layoutInfo.visibleItemsInfo.firstOrNull {
                it.index != current.index && middle.toInt() in it.offset..(it.offset + it.size)
            } ?: return
        onMove(current.index, target.index)
        draggingIndex = target.index
    }

    fun end() {
        draggingIndex = null
        initialOffset = 0
        draggedDelta = 0f
    }
}
