package io.github.me7aben.knack.ui.kit

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B
import io.github.me7aben.knack.ui.kit.BreadboardMoves as M

/** A part being dragged: which piece, where the finger is (design units) and whether it came off the board. */
internal data class PartDrag(
    val piece: String,
    val touch: Offset,
    val fromBoard: Boolean,
)

/** What the board's touch is doing right now, read by the drawing. */
@Stable
internal class BoardTouch {
    var drag by mutableStateOf<PartDrag?>(null)

    /** Tap-to-place while the finger is down: the selected piece and the span it would land on. */
    var preview by mutableStateOf<Pair<String, String>?>(null)

    /** [SceneTouch.LIFT_DP] in pixels, set once the density is known. */
    var liftPx by mutableFloatStateOf(0f)

    /** The part and span the ghost shows: where a drag would land, or the tap-to-place preview. */
    fun ghost(
        scale: Float,
        spans: List<Span>,
    ): Pair<String, Span>? {
        val dragged =
            drag?.let { d ->
                M.snapSpan(SceneTouch.lifted(d.touch, liftPx, scale), PartKind.of(d.piece), spans)?.let {
                    d.piece to
                        it
                }
            }
        return dragged ?: preview?.let { (piece, id) -> B.Spans[id]?.let { piece to it } }
    }
}

/** What the input reads from the scene on each gesture. */
internal class BoardInputState(
    val placement: Map<String, String>,
    val waiting: Map<String, Int>,
    val spans: List<Span>,
    val selected: String?,
)

/**
 * The board's gestures. On a part (in the tray or on the board): a tap selects it (tray) or moves
 * it to its next valid span (board), a drag carries it lifted above the finger and drops it where
 * the ghost is, and a long press on a placed part puts it back in the tray. On the board with a
 * part selected: the part goes to the nearest valid span with a leg near the tap, previewed by the
 * ghost while the finger is down.
 */
@Composable
internal fun Modifier.boardInput(
    enabled: Boolean,
    board: BoardTouch,
    state: BoardInputState,
    onSelect: (String?) -> Unit,
    onPlace: (Map<String, String>) -> Unit,
    onTakeOff: (Map<String, String>) -> Unit,
): Modifier {
    val haptic = rememberHaptics()
    val current by rememberUpdatedState(state)
    val select by rememberUpdatedState(onSelect)
    val place by rememberUpdatedState(onPlace)
    val takeOff by rememberUpdatedState(onTakeOff)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        board.liftPx = SceneTouch.LIFT_DP.dp.toPx()
        val touchTarget = SceneTouch.TOUCH_TARGET_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            // Read after the touch lands, so a selection made by the previous gesture counts.
            val s = current
            val (scale, offset) = B.fit(size.toSize())
            val toDesign = { p: Offset -> (p - offset) / scale }
            val point = toDesign(down.position)
            val fromTray = M.trayPieceAt(point, s.waiting)
            val piece = fromTray ?: M.placedAt(point, s.placement)
            if (piece == null) {
                s.selected?.let { tapToPlace(down, it, s, board, touchTarget / scale, toDesign)?.let(place) }
                return@awaitEachGesture
            }
            down.consume()
            val onBoard = fromTray == null
            val pressed = pressOutcome(down, viewConfiguration.touchSlop, viewConfiguration.longPressTimeoutMillis)
            val at = toDesign(pressed.position)
            when (pressed.press) {
                Press.Tap ->
                    if (onBoard) {
                        M
                            .nextSpan(
                                piece,
                                s.placement.getValue(piece),
                                s.spans,
                            )?.let { place(M.place(s.placement, piece, it.id)) }
                    } else {
                        select(if (s.selected == piece) null else piece)
                    }
                Press.LongPress ->
                    if (onBoard) {
                        haptic.perform(Haptic.Selection)
                        takeOff(s.placement - piece)
                    } else {
                        dragPiece(down, PartDrag(piece, at, onBoard), s, board, scale, toDesign)?.let(place)
                    }
                Press.Drag -> {
                    haptic.perform(Haptic.Selection)
                    val dropped = dragPiece(down, PartDrag(piece, at, onBoard), s, board, scale, toDesign)
                    when {
                        dropped != null -> place(dropped)
                        onBoard -> takeOff(s.placement - piece)
                    }
                }
            }
        }
    }
}

/** Carries a part with the finger from [start]; returns the new placement where its ghost was, or null if none. */
private suspend fun AwaitPointerEventScope.dragPiece(
    down: PointerInputChange,
    start: PartDrag,
    s: BoardInputState,
    board: BoardTouch,
    scale: Float,
    toDesign: (Offset) -> Offset,
): Map<String, String>? {
    val piece = start.piece
    board.drag = start
    drag(down.id) { change ->
        board.drag = board.drag?.copy(touch = toDesign(change.position))
        change.consume()
    }
    val last = board.drag
    board.drag = null
    return last
        ?.let { M.snapSpan(SceneTouch.lifted(it.touch, board.liftPx, scale), PartKind.of(piece), s.spans) }
        ?.let { M.place(s.placement, piece, it.id) }
}

/**
 * Tap-to-place on the board with [selected] chosen: previews the span under the finger with the
 * ghost and returns the placement on release, or null when the tap is not near a valid hole.
 */
private suspend fun AwaitPointerEventScope.tapToPlace(
    down: PointerInputChange,
    selected: String,
    s: BoardInputState,
    board: BoardTouch,
    radius: Float,
    toDesign: (Offset) -> Offset,
): Map<String, String>? {
    val kind = PartKind.of(selected)
    var span = M.spanForTap(toDesign(down.position), kind, s.spans, radius) ?: return null
    down.consume()
    board.preview = selected to span.id
    var pressed = true
    while (pressed) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        pressed = change.pressed
        if (pressed) {
            M.spanForTap(toDesign(change.position), kind, s.spans, radius)?.let {
                span = it
                board.preview = selected to it.id
            }
        }
        change.consume()
    }
    board.preview = null
    return M.place(s.placement, selected, span.id)
}
