package io.github.me7aben.knack.ui.interaction

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntSize

/** Key under which the tray (where unplaced pieces wait) is registered as a drop area. */
internal const val TRAY_ID = "\u0000tray"

/**
 * Finds where a piece dropped at [point] lands: the area that contains it, or the closest one
 * within [snap] pixels of its edge (the "magnet"). Returns null when nothing is close enough.
 */
internal fun dropTargetAt(
    areas: Map<String, Rect>,
    point: Offset,
    snap: Float,
): String? =
    areas.entries
        .filter { (_, rect) -> rect.inflate(snap).contains(point) }
        .minByOrNull { (_, rect) -> (rect.center - point).getDistanceSquared() }
        ?.key

/** A piece being dragged: where the pointer is (board coordinates) and where it grabbed the chip. */
@Immutable
internal data class ActiveDrag(
    val piece: DragPiece,
    val pointer: Offset,
    val grab: Offset,
    val chipSize: IntSize,
    val hovered: String?,
)

/** Layout bookkeeping for [DragToTarget]: where the board, chips and drop areas are on screen. */
internal class DragBoardState {
    var board: LayoutCoordinates? = null
    val chips = mutableMapOf<String, LayoutCoordinates>()
    val areas = mutableMapOf<String, LayoutCoordinates>()

    var drag by mutableStateOf<ActiveDrag?>(null)
        private set

    private fun areaBounds(): Map<String, Rect> {
        val board = board ?: return emptyMap()
        return areas.filterValues { it.isAttached }.mapValues { (_, coords) -> board.localBoundingBoxOf(coords) }
    }

    fun start(
        piece: DragPiece,
        pointerInChip: Offset,
    ): Boolean {
        val board = board
        val chip = chips[piece.id]?.takeIf { it.isAttached }
        if (board == null || chip == null) return false
        drag = ActiveDrag(piece, board.localPositionOf(chip, pointerInChip), pointerInChip, chip.size, hovered = null)
        return true
    }

    /** Moves the dragged piece; returns true when it starts hovering a new area. */
    fun move(
        delta: Offset,
        snap: Float,
    ): Boolean {
        val current = drag ?: return false
        val pointer = current.pointer + delta
        val hovered = dropTargetAt(areaBounds(), pointer, snap)
        drag = current.copy(pointer = pointer, hovered = hovered)
        return hovered != null && hovered != current.hovered
    }

    /** Ends the drag and returns the area it was dropped on, if any. */
    fun end(): String? = drag?.hovered.also { drag = null }

    fun cancel() {
        drag = null
    }
}
