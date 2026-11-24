package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs

/** A breadboard hole: a column (0 = a … 9 = j) in a numbered row, or a hole on one of the supply rails. */
sealed interface Hole {
    data class Row(
        val column: Int,
        val row: Int,
    ) : Hole

    data class Rail(
        val column: Int,
        val rail: SupplyRail,
    ) : Hole
}

/** The four supply rails: + and − along the top edge and along the bottom edge. */
enum class SupplyRail { TopMinus, TopPlus, BottomMinus, BottomPlus }

/** Where a part's two legs go. */
data class Span(
    val id: String,
    val from: Hole,
    val to: Hole,
)

/** What a piece is, read from its id: it decides which spans it fits. */
enum class PartKind {
    Jumper,
    Resistor,
    Led,
    ;

    /**
     * Whether a part of this kind fits [span], as its legs would: an LED's legs sit in two
     * neighboring rows, a resistor's legs two to four rows apart, and a jumper reaches anywhere,
     * rails included.
     */
    fun fits(span: Span): Boolean {
        val from = span.from as? Hole.Row
        val to = span.to as? Hole.Row
        val rows = if (from != null && to != null && from.column == to.column) abs(from.row - to.row) else -1
        return when (this) {
            Jumper -> true
            Led -> rows == 1
            Resistor -> rows in RESISTOR_MIN_ROWS..RESISTOR_MAX_ROWS
        }
    }

    companion object {
        private const val RESISTOR_MIN_ROWS = 2
        private const val RESISTOR_MAX_ROWS = 4

        /** The kind of the piece [id]: ids starting with "led" or "resistor"; anything else is a jumper. */
        fun of(id: String): PartKind =
            when {
                id.startsWith("led") -> Led
                id.startsWith("resistor") -> Resistor
                else -> Jumper
            }
    }
}

/**
 * Where everything sits in the breadboard scene, in design units (a 390 × 600 drawing scaled to
 * fit). Pure functions, tested without drawing; how parts move is in [BreadboardMoves].
 *
 * The board shows rows 8 to 15. Columns a–e, where the circuit is built, are wide so a finger can
 * aim at them; f–j, unused by the kit, are narrower. The + and − rails run along the top and
 * bottom edges, and the supply module at the top left feeds the top pair ([PoweredRails]). Below
 * the board, a tray holds the parts still to place.
 */
object BreadboardGeometry {
    val DesignSize = Size(390f, 600f)
    val Board = Rect(18f, 44f, 372f, 436f)
    const val FIRST_ROW = 8
    const val LAST_ROW = 15
    const val COLUMNS = 10
    private const val CHANNEL_AFTER = 5
    private const val FIRST_COLUMN_X = 62f
    private const val LEFT_PITCH = 34f
    private const val RIGHT_PITCH = 24f
    private const val CHANNEL_GAP = 30f
    private const val FIRST_ROW_Y = 136f
    private const val ROW_PITCH = 32f
    private val RailY =
        mapOf(
            SupplyRail.TopMinus to 72f,
            SupplyRail.TopPlus to 98f,
            SupplyRail.BottomMinus to 392f,
            SupplyRail.BottomPlus to 418f,
        )

    /**
     * The rails the supply module drives: the top pair only. The top and bottom pairs of a real
     * breadboard are not joined, so a circuit must return to the top − rail to be closed.
     */
    val PoweredRails: Set<SupplyRail> = setOf(SupplyRail.TopPlus, SupplyRail.TopMinus)

    /** The supply module and its switch, above the board's top-left corner. */
    val Supply = Rect(22f, 4f, 128f, 38f)
    val Switch = Offset(108f, 21f)
    const val SWITCH_RADIUS = 12f

    /** The tray of parts still to place, under the board. */
    val Tray = Rect(18f, 454f, 372f, 550f)
    private const val TRAY_Y = 502f
    private const val TRAY_FIRST_X = 62f
    private const val TRAY_PITCH = 88f

    /** The spans the scene knows, by id. A package's targets must use these ids. */
    val Spans: Map<String, Span> =
        listOf(
            Span("plus-9", Hole.Rail(1, SupplyRail.TopPlus), Hole.Row(1, 9)),
            Span("9-12", Hole.Row(2, 9), Hole.Row(2, 12)),
            Span("12-13", Hole.Row(3, 12), Hole.Row(3, 13)),
            Span("13-minus", Hole.Row(4, 13), Hole.Rail(4, SupplyRail.TopMinus)),
            Span("plus-minus", Hole.Rail(7, SupplyRail.TopPlus), Hole.Rail(7, SupplyRail.TopMinus)),
        ).associateBy { it.id }

    fun columnX(column: Int): Float =
        if (column < CHANNEL_AFTER) {
            FIRST_COLUMN_X + column * LEFT_PITCH
        } else {
            FIRST_COLUMN_X + (CHANNEL_AFTER - 1) * LEFT_PITCH + CHANNEL_GAP + (column - CHANNEL_AFTER) * RIGHT_PITCH
        }

    fun rowY(row: Int): Float = FIRST_ROW_Y + (row - FIRST_ROW) * ROW_PITCH

    fun railY(rail: SupplyRail): Float = RailY.getValue(rail)

    /** The x of the center channel between columns e and f. */
    val channelX: Float get() = (columnX(CHANNEL_AFTER - 1) + columnX(CHANNEL_AFTER)) / 2

    fun position(hole: Hole): Offset =
        when (hole) {
            is Hole.Row -> Offset(columnX(hole.column), rowY(hole.row))
            is Hole.Rail -> Offset(columnX(hole.column), railY(hole.rail))
        }

    fun middle(span: Span): Offset = (position(span.from) + position(span.to)) / 2f

    /** Where the [index]-th piece waits in the tray. */
    fun traySlot(index: Int): Offset = Offset(TRAY_FIRST_X + index * TRAY_PITCH, TRAY_Y)

    fun fit(size: Size): Pair<Float, Offset> {
        val scale = minOf(size.width / DesignSize.width, size.height / DesignSize.height)
        return scale to
            Offset((size.width - DesignSize.width * scale) / 2, (size.height - DesignSize.height * scale) / 2)
    }
}
