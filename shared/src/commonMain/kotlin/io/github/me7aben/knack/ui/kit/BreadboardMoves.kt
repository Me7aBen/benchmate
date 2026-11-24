package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B

/**
 * How parts move on the breadboard: what a press picks up, where a dragged or tapped part lands,
 * and which holes a part can reach. Pure functions on design units, tested without drawing.
 *
 * A dragged part is drawn above the finger (see [SceneTouch]) and snaps to the nearest span it
 * fits; the learner aims with the ghost drawn there.
 */
object BreadboardMoves {
    /** How far from a span's middle a lifted part may be and still snap onto it. */
    const val SNAP_RADIUS = 72f

    /** How close to a placed part's legs (or middle) a press picks it up. */
    private const val PICK_DISTANCE = 20f

    /** The touch radius of a part waiting in the tray. */
    const val TRAY_TOUCH = 40f

    /** The spans among [spans] a part of [kind] fits. */
    fun validSpans(
        kind: PartKind,
        spans: Collection<Span>,
    ): List<Span> = spans.filter { kind.fits(it) }

    /** The holes a part of [kind] can put its legs in: the ends of the spans it fits. */
    fun validHoles(
        kind: PartKind,
        spans: Collection<Span>,
    ): Set<Hole> = validSpans(kind, spans).flatMapTo(mutableSetOf()) { listOf(it.from, it.to) }

    /** The span a lifted part at [point] snaps onto: the nearest one it fits within [SNAP_RADIUS]. */
    fun snapSpan(
        point: Offset,
        kind: PartKind,
        spans: Collection<Span>,
    ): Span? =
        validSpans(kind, spans)
            .filter { (B.middle(it) - point).getDistance() <= SNAP_RADIUS }
            .minByOrNull { (B.middle(it) - point).getDistanceSquared() }

    /**
     * Tap-to-place: the span a part of [kind] goes to when the learner taps [point], the nearest
     * one it fits with a leg within [radius] of the tap.
     */
    fun spanForTap(
        point: Offset,
        kind: PartKind,
        spans: Collection<Span>,
        radius: Float,
    ): Span? =
        validSpans(kind, spans)
            .map { it to nearestLeg(it, point) }
            .filter { (_, distance) -> distance <= radius }
            .minByOrNull { (_, distance) -> distance }
            ?.first

    private fun nearestLeg(
        span: Span,
        point: Offset,
    ): Float = minOf((B.position(span.from) - point).getDistance(), (B.position(span.to) - point).getDistance())

    /** The next valid span for a placed [piece] after [current], wrapping around; null if it has no other. */
    fun nextSpan(
        piece: String,
        current: String,
        spans: List<Span>,
    ): Span? {
        val valid = validSpans(PartKind.of(piece), spans)
        val index = valid.indexOfFirst { it.id == current }
        return valid.drop(index + 1).plus(valid.take(index)).firstOrNull { it.id != current }
    }

    /** The placed piece a press at [point] picks up (near either leg or the middle), or null. */
    fun placedAt(
        point: Offset,
        placement: Map<String, String>,
    ): String? =
        placement.entries
            .mapNotNull { (piece, target) -> B.Spans[target]?.let { piece to it } }
            .filter { (_, span) ->
                listOf(B.position(span.from), B.position(span.to), B.middle(span)).any {
                    (it - point).getDistance() <=
                        PICK_DISTANCE
                }
            }.minByOrNull { (_, span) -> (B.middle(span) - point).getDistanceSquared() }
            ?.first

    /** The piece in the tray under [point], among [waiting] (piece id → tray index), or null. */
    fun trayPieceAt(
        point: Offset,
        waiting: Map<String, Int>,
    ): String? =
        waiting.entries
            .filter { (_, index) -> (B.traySlot(index) - point).getDistance() <= TRAY_TOUCH }
            .minByOrNull { (_, index) -> (B.traySlot(index) - point).getDistanceSquared() }
            ?.key

    /** Drops [piece] on [target]; a piece already there goes back to the tray. */
    fun place(
        placement: Map<String, String>,
        piece: String,
        target: String,
    ): Map<String, String> = placement.filterValues { it != target } - piece + (piece to target)
}
