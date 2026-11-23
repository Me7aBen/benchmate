@file:Suppress("MagicNumber") // Coordinates in the 240 x 230 design box of the character model.

package io.github.me7aben.knack.ui.buddy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

// The extras around the buddy: the check on its belly, sparkles when it celebrates, a sweat drop
// when it is worried.

private val Sparkle = Color(0xFFF0B03C)
private val SweatDrop = Color(0xFF8EC9F0)
private val SweatEdge = Color(0xFF3C6E91)

internal fun DrawScope.drawBellyCheck(center: Offset) {
    val check =
        Path().apply {
            moveTo(center.x - 10f, center.y)
            lineTo(center.x - 3f, center.y + 7f)
            lineTo(center.x + 11f, center.y - 8f)
        }
    drawPath(check, BellyInk, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A four-point brass star. */
internal fun DrawScope.drawSparkle(
    center: Offset,
    r: Float,
) {
    val inner = r * 0.28f
    val star =
        Path().apply {
            moveTo(center.x, center.y - r)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + r, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + r)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - r, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
    drawPath(star, Sparkle)
}

internal fun DrawScope.drawSweat(at: Offset) {
    val drop =
        Path().apply {
            moveTo(at.x, at.y - 11f)
            quadraticTo(at.x + 7f, at.y - 1f, at.x + 6f, at.y + 3f)
            quadraticTo(at.x, at.y + 10f, at.x - 6f, at.y + 3f)
            quadraticTo(at.x - 7f, at.y - 1f, at.x, at.y - 11f)
            close()
        }
    drawPath(drop, SweatDrop)
    drawPath(drop, SweatEdge, style = Stroke(1.5f))
}
