@file:Suppress("MagicNumber") // Coordinates in the 240 x 230 design box of the character model.

package io.github.me7aben.knack.ui.buddy

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** The design box every [BuddyShape] number lives in. */
internal val BuddyDesignSize = Size(240f, 230f)

// Benchmate's buddy is a small solar lantern: a rounded box of sunny plastic, a dark visor with
// two glowing eyes, short arms, and a solar cell on a stalk. The mood numbers of [BuddyShape] move
// the same parts: the box squashes, dents and leans, the arms sit where the lobes would, and the
// eye lids follow the ring cut.
internal val BuddyBody = Color(0xFFFFC531)
private val BuddyLine = Color(0xFF10302A)
private val Visor = Color(0xFF10302A)
private val Glow = Color(0xFFFFF1B8)
private val Cell = Color(0xFF2550D9)
private val CellLine = Color(0xFF9DB3FF)
internal val BellyInk = Color(0xFF10302A)
private val Shadow = Color(0x30000000)

private const val CENTER_X = 120f
private const val BODY_POINTS = 32
private const val SQUIRCLE = 0.55f
private const val LINE = 5f
private const val ARM_R = 13f
private const val STALK = 26f
private const val CELL_W = 46f
private const val CELL_H = 16f
private const val CELL_TILT = -8f
private const val EYE_RX = 9f
private const val EYE_RY = 12f
private const val DEG = (PI / 180).toFloat()

/** What moves on top of the shape every frame. */
internal class BuddyFrame(
    val blink: Float,
    val belly: BellyGlyph?,
    val bellyText: TextLayoutResult?,
    val sparkles: Boolean,
    val sweat: Boolean,
)

/** Draws the buddy scaled to fit, bottom-centered. */
internal fun DrawScope.drawBuddy(
    shape: BuddyShape,
    frame: BuddyFrame,
) {
    val scale = min(size.width / BuddyDesignSize.width, size.height / BuddyDesignSize.height)
    val left = (size.width - BuddyDesignSize.width * scale) / 2
    val top = size.height - BuddyDesignSize.height * scale
    translate(left, top) {
        scale(scale, pivot = Offset.Zero) { drawBuddyInDesignBox(shape, frame) }
    }
}

private fun DrawScope.drawBuddyInDesignBox(
    p: BuddyShape,
    frame: BuddyFrame,
) {
    val lowest = p.cy + p.ry * p.bottom
    val shadowRx = p.rx * (1 + p.spread) * 1.05f
    drawOval(Shadow, Offset(CENTER_X - shadowRx, lowest + 4f - 6f), Size(shadowRx * 2, 12f))

    drawCell(p)
    drawArm(p, p.leftAngle)
    drawArm(p, p.rightAngle)
    val body = bodyPath(p)
    drawPath(body, BuddyBody)
    drawPath(body, BuddyLine, style = Stroke(LINE, join = StrokeJoin.Round))

    drawVisor(p, frame.blink)

    val bellyCenter = Offset(CENTER_X + p.lean * 0.2f, p.cy + p.ry * 0.56f * p.bottom)
    when (frame.belly) {
        BellyGlyph.Check -> drawBellyCheck(bellyCenter)
        is BellyGlyph.Sign ->
            frame.bellyText?.let {
                drawText(it, topLeft = bellyCenter - Offset(it.size.width / 2f, it.size.height / 2f))
            }
        null -> Unit
    }
    if (frame.sparkles || p.happy > 0.5f) {
        drawSparkle(Offset(42f, 66f), 14f)
        drawSparkle(Offset(206f, 70f), 10f)
    }
    if (frame.sweat) drawSweat(Offset(CENTER_X + p.rx * 0.95f, p.cy - p.ry * 0.75f))
}

/** A rounded box (a squircle) that squashes, spreads at the bottom, leans and dents at the top. */
private fun bodyPath(p: BuddyShape): Path {
    val points =
        List(BODY_POINTS) { i ->
            val t = i.toFloat() / BODY_POINTS * 2 * PI.toFloat() - PI.toFloat() / 2
            val s = sin(t)
            val c = cos(t)
            val sx = sign(c) * abs(c).pow(SQUIRCLE)
            val sy = sign(s) * abs(s).pow(SQUIRCLE)
            var x = CENTER_X + sx * p.rx * (1 + if (s > 0) p.spread * s else 0f) + if (s < 0) p.lean * -s else 0f
            var y = p.cy + sy * p.ry * if (s > 0) p.bottom else p.top
            if (s < 0) y += p.dent * (1 - abs(c)).pow(2)
            x = x.coerceIn(LINE, BuddyDesignSize.width - LINE)
            Offset(x, y)
        }
    val n = points.size
    return Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 0 until n) {
            val a = points[(i - 1 + n) % n]
            val b = points[i]
            val c = points[(i + 1) % n]
            val e = points[(i + 2) % n]
            cubicTo(
                b.x + (c.x - a.x) / 6,
                b.y + (c.y - a.y) / 6,
                c.x - (e.x - b.x) / 6,
                c.y - (e.y - b.y) / 6,
                c.x,
                c.y,
            )
        }
        close()
    }
}

/** The solar cell on its stalk, on top of the box; it follows the lean and the dent. */
private fun DrawScope.drawCell(p: BuddyShape) {
    val base = Offset(CENTER_X + p.lean, p.cy - p.ry * p.top + p.dent + LINE)
    val tip = base - Offset(0f, STALK)
    drawLine(BuddyLine, base, tip, LINE, cap = StrokeCap.Round)
    rotate(CELL_TILT + p.lean * 0.8f, tip) {
        val topLeft = tip - Offset(CELL_W / 2, CELL_H)
        drawRoundRect(Cell, topLeft, Size(CELL_W, CELL_H), CornerRadius(3f))
        for (k in 1 until 3) {
            val x = topLeft.x + CELL_W * k / 3
            drawLine(CellLine, Offset(x, topLeft.y + 2f), Offset(x, topLeft.y + CELL_H - 2f), 1.5f)
        }
        drawRoundRect(BuddyLine, topLeft, Size(CELL_W, CELL_H), CornerRadius(3f), style = Stroke(3.5f))
    }
}

/** A short round arm where the mood puts it (the lobe angle), half hidden behind the box. */
private fun DrawScope.drawArm(
    p: BuddyShape,
    degrees: Float,
) {
    val r = ARM_R * p.lobeSize
    val reach = p.lobeDistance * 1.2f
    val center =
        Offset(
            CENTER_X + cos(degrees * DEG) * p.rx * reach,
            p.cy + sin(degrees * DEG) * p.ry * reach,
        )
    drawCircle(BuddyBody, r, center)
    drawCircle(BuddyLine, r, center, style = Stroke(LINE * 0.8f))
}

/** The dark visor across the face and the two glowing eyes in it, with lids that follow the cut. */
private fun DrawScope.drawVisor(
    p: BuddyShape,
    blink: Float,
) {
    val w = p.rx * 1.36f
    val h = p.ry * 0.62f
    val center = Offset(CENTER_X + p.lean * 0.45f, p.cy - p.ry * 0.2f * p.top + p.dent * 0.4f)
    val topLeft = center - Offset(w / 2, h / 2)
    drawRoundRect(Visor, topLeft, Size(w, h), CornerRadius(h * 0.42f))
    val cut = max(p.cut, blink)
    val slope = if (blink > p.cut) 0f else p.slope
    listOf(-1f, 1f).forEach { side ->
        val eye =
            Offset(
                center.x + side * w * 0.24f + p.gazeX * EYE_RX * 0.6f,
                center.y + p.gazeY * EYE_RY * 0.35f,
            )
        val rx = EYE_RX * p.pupil
        val ry = EYE_RY * p.pupil
        if (p.happy > 0.5f) {
            val arc =
                Path().apply {
                    moveTo(eye.x - rx, eye.y + ry * 0.35f)
                    quadraticTo(eye.x, eye.y - ry * 1.1f, eye.x + rx, eye.y + ry * 0.35f)
                }
            drawPath(arc, Glow, style = Stroke(5f, cap = StrokeCap.Round))
        } else {
            drawOval(Glow, eye - Offset(rx, ry), Size(rx * 2, ry * 2))
            if (cut > 0f) {
                // The lid: visor color from above down to a slanted line; the outer side drops with a positive slope.
                val lidY = eye.y - ry + cut * 2 * ry
                val tilt = slope * ry * 0.6f
                val lid =
                    Path().apply {
                        moveTo(eye.x - rx - 2f, eye.y - ry - 2f)
                        lineTo(eye.x + rx + 2f, eye.y - ry - 2f)
                        lineTo(eye.x + rx + 2f, lidY + tilt * side)
                        lineTo(eye.x - rx - 2f, lidY - tilt * side)
                        close()
                    }
                drawPath(lid, Visor)
            }
        }
    }
}
