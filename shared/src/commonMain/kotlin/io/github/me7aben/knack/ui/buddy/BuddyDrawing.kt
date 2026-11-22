package io.github.me7aben.knack.ui.buddy

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// The buddy is a small multimeter: the face is on its LCD, the selector knob turns with its mood
// and the two probe cables are its arms. Drawn in a 200 x 240 design box, then scaled to fit.
internal val BuddyDesignSize = Size(200f, 240f)

private val BodyColor = Color(0xFF2B5F7F)
private val BodyEdge = Color(0xFF173A4F)
private val LcdColor = Color(0xFFB9CBA6)
private val LcdInk = Color(0xFF22301C)
private val KnobRing = Color(0xFFC9A14A)
private val KnobFace = Color(0xFF2F3A40)
private val RedLead = Color(0xFFD6342C)
private val BlackLead = Color(0xFF4A5157) // charcoal, so the "black" lead shows on dark backgrounds too
private val ProbeTip = Color(0xFFC8CDD2)
private val BulbGlass = Color(0xFFF6C945)
private val BulbBase = Color(0xFF8D9CA6)
private val Sweat = Color(0xFF8EC9F0)
private val SparkleColors = listOf(Color(0xFFF6C945), Color(0xFF7FD9A0), Color(0xFFE8711A), Color(0xFF97CBEE))

private val Body = Rect(40f, 30f, 160f, 190f)
private val BodyCorner = CornerRadius(22f)
private val Lcd = Rect(54f, 44f, 146f, 106f)
private val LcdCorner = CornerRadius(8f)
private val LeftEye = Offset(80f, 68f)
private val RightEye = Offset(120f, 68f)
private val EyeSize = Size(12f, 17f)
private val MouthCenter = Offset(100f, 90f)
private const val MOUTH_HALF_WIDTH = 13f
private val Knob = Offset(100f, 145f)
private const val KNOB_RADIUS = 22f
private const val KNOB_RING = 4f
private val Jacks = listOf(Offset(72f, 178f) to BlackLead, Offset(128f, 178f) to RedLead)
private const val JACK_RADIUS = 6f
private val Feet = listOf(Rect(62f, 188f, 86f, 200f), Rect(114f, 188f, 138f, 200f))
private val LeftShoulder = Offset(40f, 128f)
private val RightShoulder = Offset(160f, 128f)
private const val ARM_LENGTH = 58f
private const val ARM_WIDTH = 6f
private const val TIP_RADIUS = 5f
private const val INK_WIDTH = 4f
private val Bulb = Offset(178f, 26f)
private const val BULB_RADIUS = 13f
private val SweatDrop = Offset(160f, 34f)
private val SparkleSpots = listOf(Offset(18f, 30f), Offset(184f, 70f), Offset(22f, 96f), Offset(176f, 120f))
private const val SPARKLE_ARM = 7f
private val FootCorner = CornerRadius(4f)
private const val EDGE_WIDTH = 3f
private const val ARC_EYE_GROW = 4f
private const val SMILE_START = 20f
private const val FROWN_START = 200f
private const val MOUTH_SWEEP = 140f
private const val HALF_TURN = 180f
private const val FROWN_DROP = 3f
private const val GLOW_ALPHA = 0.3f
private const val GLOW_SIZE = 1.4f
private const val GLOW_PULSE = 0.25f
private val BulbBaseOffset = Offset(-6f, 10f)
private val BulbBaseSize = Size(12f, 9f)
private const val SPARKLE_WIDTH = 3f
private const val DEGREES_TO_RADIANS = (PI / 180).toFloat()

/** Live animation values that change the drawing. */
internal class BuddyMotion(
    val blink: Float,
    val pulse: Float,
)

internal fun DrawScope.drawBuddy(
    pose: BuddyPose,
    motion: BuddyMotion,
) {
    val factor = min(size.width / BuddyDesignSize.width, size.height / BuddyDesignSize.height)
    val dx = (size.width - BuddyDesignSize.width * factor) / 2
    val dy = (size.height - BuddyDesignSize.height * factor) / 2
    translate(dx, dy) {
        scale(factor, factor, pivot = Offset.Zero) {
            drawArm(LeftShoulder, pose.leftArm, direction = -1f, color = BlackLead)
            drawArm(RightShoulder, pose.rightArm, direction = 1f, color = RedLead)
            Feet.forEach { drawRoundRect(BodyEdge, it.topLeft, it.size, FootCorner) }
            drawRoundRect(BodyColor, Body.topLeft, Body.size, BodyCorner)
            drawRoundRect(BodyEdge, Body.topLeft, Body.size, BodyCorner, style = Stroke(EDGE_WIDTH))
            drawRoundRect(LcdColor, Lcd.topLeft, Lcd.size, LcdCorner)
            drawEyes(pose.eyes, motion.blink)
            drawMouth(pose.mouth)
            drawKnob(pose.knob)
            Jacks.forEach { (center, color) -> drawCircle(color, JACK_RADIUS, center) }
            if (pose.bulb) drawBulb(motion.pulse)
            if (pose.sweat) drawSweat()
            if (pose.sparkles) drawSparkles(motion.pulse)
        }
    }
}

private fun DrawScope.drawArm(
    shoulder: Offset,
    degrees: Float,
    direction: Float,
    color: Color,
) {
    val angle = degrees * DEGREES_TO_RADIANS
    val hand = shoulder + Offset(direction * ARM_LENGTH * sin(angle), ARM_LENGTH * cos(angle))
    val elbow = (shoulder + hand) / 2f + Offset(direction * ARM_LENGTH * 0.2f, 0f)
    val cable =
        Path().apply {
            moveTo(shoulder.x, shoulder.y)
            quadraticTo(elbow.x, elbow.y, hand.x, hand.y)
        }
    drawPath(cable, color, style = Stroke(ARM_WIDTH, cap = StrokeCap.Round))
    drawCircle(ProbeTip, TIP_RADIUS, hand)
}

private fun DrawScope.drawEyes(
    eyes: Eyes,
    blink: Float,
) {
    listOf(LeftEye, RightEye).forEach { center ->
        when (eyes) {
            Eyes.Arcs ->
                drawArc(
                    LcdInk,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = center - Offset(EyeSize.width / 2 + 2, EyeSize.width / 2),
                    size = Size(EyeSize.width + ARC_EYE_GROW, EyeSize.width + ARC_EYE_GROW),
                    style = Stroke(INK_WIDTH, cap = StrokeCap.Round),
                )
            else -> {
                val grow = if (eyes == Eyes.Wide) 1.25f else 1f
                val eye = Size(EyeSize.width * grow, EyeSize.height * grow * blink.coerceAtLeast(0.1f))
                drawOval(LcdInk, center - Offset(eye.width / 2, eye.height / 2), eye)
            }
        }
    }
}

private fun DrawScope.drawMouth(mouth: Mouth) {
    val left = MouthCenter - Offset(MOUTH_HALF_WIDTH, 0f)
    val box = Size(MOUTH_HALF_WIDTH * 2, MOUTH_HALF_WIDTH)
    val ink = Stroke(INK_WIDTH, cap = StrokeCap.Round)
    when (mouth) {
        Mouth.Line -> drawLine(LcdInk, left, MouthCenter + Offset(MOUTH_HALF_WIDTH, 0f), INK_WIDTH, StrokeCap.Round)
        Mouth.Smile ->
            drawArc(
                LcdInk,
                SMILE_START,
                MOUTH_SWEEP,
                false,
                left - Offset(0f, box.height / 2),
                box,
                style = ink,
            )
        Mouth.Grin -> drawArc(LcdInk, 0f, HALF_TURN, true, left - Offset(0f, box.height / 2), box)
        Mouth.Frown ->
            drawArc(
                LcdInk,
                FROWN_START,
                MOUTH_SWEEP,
                false,
                left + Offset(0f, box.height / FROWN_DROP),
                box,
                style = ink,
            )
        Mouth.Oh -> drawCircle(LcdInk, MOUTH_HALF_WIDTH / 2, MouthCenter, style = ink)
    }
}

private fun DrawScope.drawKnob(degrees: Float) {
    drawCircle(KnobRing, KNOB_RADIUS, Knob)
    drawCircle(KnobFace, KNOB_RADIUS - KNOB_RING, Knob)
    rotate(degrees, pivot = Knob) {
        drawLine(KnobRing, Knob, Knob - Offset(0f, KNOB_RADIUS - KNOB_RING - 2f), INK_WIDTH, StrokeCap.Round)
    }
}

private fun DrawScope.drawBulb(pulse: Float) {
    val glow = 1f + pulse * GLOW_PULSE
    drawCircle(BulbGlass.copy(alpha = GLOW_ALPHA), BULB_RADIUS * glow * GLOW_SIZE, Bulb)
    drawCircle(BulbGlass, BULB_RADIUS, Bulb)
    drawRoundRect(BulbBase, Bulb + BulbBaseOffset, BulbBaseSize, CornerRadius(2f))
}

private fun DrawScope.drawSweat() {
    val drop =
        Path().apply {
            moveTo(SweatDrop.x, SweatDrop.y)
            quadraticTo(SweatDrop.x + 9f, SweatDrop.y + 14f, SweatDrop.x, SweatDrop.y + 18f)
            quadraticTo(SweatDrop.x - 9f, SweatDrop.y + 14f, SweatDrop.x, SweatDrop.y)
            close()
        }
    drawPath(drop, Sweat)
}

private fun DrawScope.drawSparkles(pulse: Float) {
    SparkleSpots.forEachIndexed { i, spot ->
        val arm = SPARKLE_ARM * (0.6f + 0.4f * ((pulse + i * 0.25f) % 1f))
        val color = SparkleColors[i % SparkleColors.size]
        drawLine(color, spot - Offset(arm, 0f), spot + Offset(arm, 0f), SPARKLE_WIDTH, StrokeCap.Round)
        drawLine(color, spot - Offset(0f, arm), spot + Offset(0f, arm), SPARKLE_WIDTH, StrokeCap.Round)
    }
}
