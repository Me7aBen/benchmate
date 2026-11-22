package io.github.me7aben.knack.ui.feedback

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.sound_off
import io.github.me7aben.knack.resources.sound_on
import org.jetbrains.compose.resources.stringResource

/** Chip that turns the feedback sounds on and off. */
@Composable
fun SoundToggle(
    muted: Boolean,
    onMutedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = !muted,
        onClick = { onMutedChange(!muted) },
        label = { Text(stringResource(if (muted) Res.string.sound_off else Res.string.sound_on)) },
        leadingIcon = { SpeakerIcon(muted, LocalContentColor.current) },
        modifier = modifier,
    )
}

private const val BODY_RIGHT = 0.45f
private const val CONE_TOP = 0.18f
private const val CONE_BOTTOM = 0.82f
private const val BOX_TOP = 0.36f
private const val BOX_BOTTOM = 0.64f
private const val BOX_LEFT = 0.08f
private const val BOX_RIGHT = 0.25f
private const val WAVE_START = 0.58f
private const val WAVE_STEP = 0.16f
private const val WAVE_SWEEP = 90f

@Composable
private fun SpeakerIcon(
    muted: Boolean,
    color: Color,
) {
    Canvas(Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val body =
            Path().apply {
                moveTo(BOX_LEFT * w, BOX_TOP * h)
                lineTo(BOX_RIGHT * w, BOX_TOP * h)
                lineTo(BODY_RIGHT * w, CONE_TOP * h)
                lineTo(BODY_RIGHT * w, CONE_BOTTOM * h)
                lineTo(BOX_RIGHT * w, BOX_BOTTOM * h)
                lineTo(BOX_LEFT * w, BOX_BOTTOM * h)
                close()
            }
        drawPath(body, color)
        val stroke = 1.6.dp.toPx()
        if (muted) drawCross(color, stroke) else drawWaves(color, stroke)
    }
}

private fun DrawScope.drawWaves(
    color: Color,
    stroke: Float,
) {
    for (i in 0..1) {
        val radius = (WAVE_START - BODY_RIGHT + WAVE_STEP * (i + 1)) * size.width
        drawArc(
            color = color,
            startAngle = -WAVE_SWEEP / 2,
            sweepAngle = WAVE_SWEEP,
            useCenter = false,
            topLeft = Offset(BODY_RIGHT * size.width - radius, size.height / 2 - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCross(
    color: Color,
    stroke: Float,
) {
    val left = WAVE_START * size.width
    val right = size.width
    val top = BOX_TOP * size.height
    val bottom = BOX_BOTTOM * size.height
    drawLine(color, Offset(left, top), Offset(right, bottom), stroke, StrokeCap.Round)
    drawLine(color, Offset(left, bottom), Offset(right, top), stroke, StrokeCap.Round)
}
