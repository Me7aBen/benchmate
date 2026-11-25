package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp

private const val SHADE = 0.32f
private const val LIGHT = 0.45f
private const val STRIPE_PITCH = 2.4f
private const val STRIPE_WIDTH = 0.9f
private const val OUTLINE = 0.12f
private const val CORE = 0.32f
private const val STRIPE_SHINE = 0.35f
private const val STRIPE_SHINE_STOP = 0.4f
private const val STRIPE_SHADE = 0.25f
private const val BODY_MID = 0.35f

/**
 * A straight insulated wire from [startX] to [endX] at height [y], [thickness] thick, drawn round: a
 * shaded body (light on top, dark below), the stripe of a striped wire as the spiral bands real
 * T568B wires have, and the copper core showing at the cut end when [copperEnd].
 */
internal fun DrawScope.drawInsulatedWire(
    startX: Float,
    endX: Float,
    y: Float,
    thickness: Float,
    color: WireColor,
    alpha: Float = 1f,
    copperEnd: Boolean = true,
) {
    if (endX <= startX) return
    val top = y - thickness / 2
    val size = Size(endX - startX, thickness)
    val corner = CornerRadius(thickness / 2)
    val body =
        Brush.verticalGradient(
            0f to lerp(color.base, Color.White, LIGHT),
            BODY_MID to color.base,
            1f to lerp(color.base, Color.Black, SHADE),
            startY = top,
            endY = top + thickness,
        )
    drawRoundRect(
        SceneInk.Ink.copy(alpha = alpha),
        Offset(startX, top),
        size,
        corner,
        style =
            Stroke(
                thickness * OUTLINE,
            ),
    )
    drawRoundRect(body, Offset(startX, top), size, corner, alpha = alpha)
    color.stripe?.let { stripe ->
        clipRect(startX, top, endX, top + thickness) {
            var x = startX - thickness
            while (x < endX) {
                val band =
                    Path().apply {
                        moveTo(x, top + thickness)
                        lineTo(x + thickness * STRIPE_WIDTH, top + thickness)
                        lineTo(x + thickness * (STRIPE_WIDTH + 1), top)
                        lineTo(x + thickness, top)
                        close()
                    }
                drawPath(band, stripe, alpha = alpha)
                x += thickness * STRIPE_PITCH
            }
        }
        // The stripe is under the same light as the wire.
        drawRoundRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = STRIPE_SHINE),
                STRIPE_SHINE_STOP to Color.Transparent,
                1f to Color.Black.copy(alpha = STRIPE_SHADE),
                startY = top,
                endY = top + thickness,
            ),
            Offset(startX, top),
            size,
            corner,
            alpha = alpha,
        )
    }
    if (copperEnd) {
        drawCircle(SceneInk.Copper.copy(alpha = alpha), thickness * CORE, Offset(endX - thickness / 2, y))
    }
}
