package io.github.me7aben.knack.ui.buddy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.buddy_say_again
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.squashClickable
import org.jetbrains.compose.resources.stringResource

private const val WIGGLE_DEGREES = 10f
private const val WIGGLE_MILLIS = 120
private const val WIGGLES = 2
private const val DOTS = 3
private const val TAIL_FRACTION = 0.72f
private const val BODY_FRACTION = 0.74f

/**
 * A small speech bubble with three dots next to the buddy's head: the buddy has something it can
 * say again. It shows while [visible] (the message exists but its bubble is closed), wiggles once
 * when it appears so the eye finds it, and a tap on it does the same as a tap on the buddy.
 */
@Composable
fun SayAgainBadge(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val label = stringResource(Res.string.buddy_say_again)
    AnimatedVisibility(visible, modifier, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
        val tilt = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            repeat(WIGGLES) {
                tilt.animateTo(WIGGLE_DEGREES, tween(WIGGLE_MILLIS))
                tilt.animateTo(-WIGGLE_DEGREES, tween(WIGGLE_MILLIS))
            }
            tilt.animateTo(0f, tween(WIGGLE_MILLIS))
        }
        val bench = KnackTheme.bench
        Canvas(
            Modifier
                .size(width = 40.dp, height = 32.dp)
                .graphicsLayer { rotationZ = tilt.value }
                .squashClickable(onClickLabel = label, onClick = onClick)
                .testTag("buddy-say-again"),
        ) {
            val ink = 2.dp.toPx()
            val body = Size(size.width - ink, size.height * BODY_FRACTION)
            val corner = CornerRadius(body.height / 2)
            val tail =
                Path().apply {
                    moveTo(size.width * TAIL_FRACTION - ink * 3, body.height - ink)
                    lineTo(size.width * TAIL_FRACTION + ink * 2, size.height - ink)
                    lineTo(size.width * TAIL_FRACTION + ink * 2, body.height - ink)
                    close()
                }
            drawPath(tail, bench.paper)
            drawPath(tail, bench.ink, style = Stroke(ink))
            drawRoundRect(bench.paper, Offset(ink / 2, ink / 2), body, corner)
            drawRoundRect(bench.ink, Offset(ink / 2, ink / 2), body, corner, style = Stroke(ink))
            val r = body.height / 9
            for (i in 1..DOTS) {
                drawCircle(bench.ink, r, Offset(body.width * i / (DOTS + 1) + ink / 2, body.height / 2 + ink / 2))
            }
        }
    }
}
