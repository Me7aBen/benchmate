package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter

// The LED close-up in design units of a 390 × 300 drawing.
private val DesignSize = Size(390f, 300f)
private val Dome = Rect(150f, 30f, 240f, 150f)
private val Rim = Rect(140f, 136f, 250f, 156f)
private const val FLAT_EDGE_X = 236f
private const val LONG_LEG_X = 170f
private const val SHORT_LEG_X = 220f
private const val LEG_TOP = 156f
private const val LONG_LEG_BOTTOM = 290f
private const val SHORT_LEG_BOTTOM = 250f
private const val LEG = 6f
private const val INK = 3.5f
private const val SHINE_INSET = 18f
private const val SHINE_WIDTH = 14f
private const val SHINE_HEIGHT = 40f
private const val DOME_RADIUS = 45f

private val LedRed = Color(0xFFD7262E)
private val LedRim = Color(0xFFB71C1C)
private val Leg = Color(0xFF9AA4A8)
private val Shine = Color(0x66FFFFFF)

/**
 * A red 5 mm LED seen from the side: the long leg (anode) on the left, the short leg (cathode) on
 * the right next to the flat edge of the rim. Used to find the anode before building.
 */
class LedPainter : Painter() {
    override val intrinsicSize: Size = DesignSize

    override fun DrawScope.onDraw() {
        scale(size.width / DesignSize.width, size.height / DesignSize.height, pivot = Offset.Zero) { drawLed() }
    }

    private fun DrawScope.drawLed() {
        leg(LONG_LEG_X, LONG_LEG_BOTTOM)
        leg(SHORT_LEG_X, SHORT_LEG_BOTTOM)
        val dome =
            Path().apply {
                moveTo(Dome.left, Dome.bottom)
                lineTo(Dome.left, Dome.top + DOME_RADIUS)
                cubicTo(
                    Dome.left,
                    Dome.top - DOME_RADIUS / 3,
                    Dome.right,
                    Dome.top - DOME_RADIUS / 3,
                    Dome.right,
                    Dome.top + DOME_RADIUS,
                )
                lineTo(Dome.right, Dome.bottom)
                close()
            }
        drawPath(dome, LedRed)
        drawPath(dome, SceneInk.Ink, style = Stroke(INK))
        drawRoundRect(
            Shine,
            Dome.topLeft + Offset(SHINE_INSET, SHINE_INSET),
            Size(SHINE_WIDTH, SHINE_HEIGHT),
            CornerRadius(
                SHINE_WIDTH / 2,
            ),
        )
        val rim =
            Path().apply {
                moveTo(Rim.left, Rim.top)
                lineTo(FLAT_EDGE_X, Rim.top)
                lineTo(FLAT_EDGE_X, Rim.bottom)
                lineTo(Rim.left, Rim.bottom)
                close()
            }
        drawPath(rim, LedRim)
        drawPath(rim, SceneInk.Ink, style = Stroke(INK))
    }

    private fun DrawScope.leg(
        x: Float,
        bottom: Float,
    ) {
        drawLine(SceneInk.Ink, Offset(x, LEG_TOP), Offset(x, bottom), LEG + INK, StrokeCap.Round)
        drawLine(Leg, Offset(x, LEG_TOP), Offset(x, bottom), LEG, StrokeCap.Round)
    }
}
