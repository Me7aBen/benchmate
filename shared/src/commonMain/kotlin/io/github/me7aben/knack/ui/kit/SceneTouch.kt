package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange

/**
 * Touch rules shared by the bench scenes. A dragged object is drawn [LIFT_DP] above the finger so
 * the finger never covers it, and every target answers within [TOUCH_TARGET_DP] of a tap even when
 * it is drawn smaller (platform guidelines ask for 44–48).
 */
object SceneTouch {
    /** How far above the touch point a dragged object is drawn, in dp. */
    const val LIFT_DP = 64f

    /** The smallest effective touch target, in dp. */
    const val TOUCH_TARGET_DP = 48f

    /** Where a dragged object is drawn: [liftPx] screen pixels above [touch], at canvas [scale]. */
    fun lifted(
        touch: Offset,
        liftPx: Float,
        scale: Float,
    ): Offset = touch - Offset(0f, liftPx / scale)
}

/** How a press on an object ended up: released in place, moved past the slop, or held. */
internal enum class Press { Tap, Drag, LongPress }

/** How a press ended up, and where the pointer was last seen. */
internal class PressResult(
    val press: Press,
    val position: Offset,
)

/**
 * Waits until the press is released (a tap), moves past [slop] (a drag) or lasts [longPressMillis].
 * The result keeps the last position, so a drag continues from where it crossed the slop.
 */
internal suspend fun AwaitPointerEventScope.pressOutcome(
    down: PointerInputChange,
    slop: Float,
    longPressMillis: Long,
): PressResult {
    var last = down.position
    val press =
        withTimeoutOrNull(longPressMillis) {
            var outcome: Press? = null
            while (outcome == null) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change != null) last = change.position
                outcome =
                    when {
                        change == null || !change.pressed -> Press.Tap
                        (change.position - down.position).getDistance() > slop -> Press.Drag
                        else -> null
                    }
            }
            outcome
        } ?: Press.LongPress
    return PressResult(press, last)
}
