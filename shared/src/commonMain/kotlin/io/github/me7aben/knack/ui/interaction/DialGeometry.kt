package io.github.me7aben.knack.ui.interaction

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/** The dial sweeps 270°, from the bottom-left (135°, clockwise from 3 o'clock) to the bottom-right. */
internal const val DIAL_START_DEGREES = 135f
internal const val DIAL_SWEEP_DEGREES = 270f
private const val FULL_TURN = 360f
private const val HALF_TURN = 180f

/** Rounds [value] to the nearest multiple of [step] from the start of [range]; step 0 keeps it as is. */
internal fun snapToStep(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
): Float {
    val clamped = value.coerceIn(range)
    if (step <= 0f) return clamped
    val snapped = range.start + ((clamped - range.start) / step).roundToInt() * step
    return snapped.coerceIn(range)
}

/** Angle (degrees, clockwise from 3 o'clock) where [value] sits on the dial. */
internal fun dialAngleFor(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
): Float {
    val fraction = (value.coerceIn(range) - range.start) / (range.endInclusive - range.start)
    return DIAL_START_DEGREES + fraction * DIAL_SWEEP_DEGREES
}

/**
 * Value under [pointer] for a dial centered at [center]. In the dead zone at the bottom the value
 * sticks to the closest end, so the dial never jumps from max to min.
 */
internal fun dialValueAt(
    pointer: Offset,
    center: Offset,
    range: ClosedFloatingPointRange<Float>,
    step: Float = 0f,
): Float {
    val degrees = (atan2(pointer.y - center.y, pointer.x - center.x) * HALF_TURN / PI).toFloat()
    val fromStart = ((degrees - DIAL_START_DEGREES) % FULL_TURN + FULL_TURN) % FULL_TURN
    val clamped =
        when {
            fromStart <= DIAL_SWEEP_DEGREES -> fromStart
            fromStart < DIAL_SWEEP_DEGREES + (FULL_TURN - DIAL_SWEEP_DEGREES) / 2 -> DIAL_SWEEP_DEGREES
            else -> 0f
        }
    val value = range.start + clamped / DIAL_SWEEP_DEGREES * (range.endInclusive - range.start)
    return snapToStep(value, range, step)
}

private const val TEN = 10

/** Formats [value] with as many decimals as [step] needs (0 for whole steps, up to 2), without platform APIs. */
internal fun formatValue(
    value: Float,
    step: Float,
): String {
    val decimals =
        when {
            step >= 1f -> 0
            step >= 1f / TEN -> 1
            else -> 2
        }
    var factor = 1
    repeat(decimals) { factor *= TEN }
    val scaled = (value * factor).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val whole = kotlin.math.abs(scaled) / factor
    if (decimals == 0) return "$sign$whole"
    val fraction = (kotlin.math.abs(scaled) % factor).toString().padStart(decimals, '0')
    return "$sign$whole.$fraction"
}
