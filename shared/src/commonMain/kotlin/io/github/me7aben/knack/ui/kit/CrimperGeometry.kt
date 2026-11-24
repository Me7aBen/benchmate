package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.PI

/**
 * Where the crimper scene's parts sit, in design units (a 390 × 560 drawing scaled to fit), and how
 * dragging the handle turns into a squeeze. Pure functions, tested without drawing.
 */
object CrimperGeometry {
    val DesignSize = Size(390f, 560f)

    /** The knob on the right handle when the tool is open. */
    val KnobOpen = Offset(300f, 452f)

    /** How far left the knob travels from open to fully squeezed. */
    const val TRAVEL = 110f
    const val KNOB_RADIUS = 46f
    val GaugeCenter = Offset(195f, 362f)
    const val GAUGE_RADIUS = 78f
    const val ARC_START = (PI * 1.1).toFloat()
    const val ARC_END = (PI * 1.9).toFloat()

    /** Squeezes shorter than this are taken as a stray touch and not reported. */
    const val MIN_REPORTED = 0.02f

    private const val MAX_TILT = 14f

    /** How squeezed the tool is after dragging the knob [dx] design units (left is negative). */
    fun fraction(dx: Float): Float = if (dx >= 0f) 0f else (-dx / TRAVEL).coerceAtMost(1f)

    /** Where the knob is at [fraction]. */
    fun knobAt(fraction: Float): Offset = KnobOpen - Offset(TRAVEL * fraction, 0f)

    /** Whether a press at [point] grabs the knob at [fraction]. */
    fun grabsKnob(
        point: Offset,
        fraction: Float,
    ): Boolean = (point - knobAt(fraction)).getDistance() <= KNOB_RADIUS

    /** The gauge angle (radians) for [fraction]. */
    fun angleAt(fraction: Float): Float = ARC_START + (ARC_END - ARC_START) * fraction

    /** How far each handle is opened, in degrees, at [fraction]. */
    fun handleTilt(fraction: Float): Float = (1f - fraction) * MAX_TILT

    /** The transform that fits the design into [size]: scale and top-left offset, centered. */
    fun fit(size: Size): Pair<Float, Offset> {
        val scale = minOf(size.width / DesignSize.width, size.height / DesignSize.height)
        return scale to
            Offset((size.width - DesignSize.width * scale) / 2, (size.height - DesignSize.height * scale) / 2)
    }
}
