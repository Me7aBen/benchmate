package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.hold_button
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.NumericStyle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT = 100
private const val PRESSED_SCALE = 0.94f
private const val WINDOW_ALPHA = 0.5f
private const val VERDICT_KEY = "hold"
private const val GROOVE_ALPHA = 0.25f
private const val GROOVE_INSET = 4

/**
 * Press and hold: a gauge fills over [fillMillis] while the button is held, and the learner lets go
 * inside the highlighted [window] (fractions of the gauge, e.g. 0.7..0.9). Generic: [onRelease] gets
 * how full the gauge was (1 means held to the end); the caller decides and passes [mark]. A haptic
 * tick and a soft sound ([FeedbackEvent.InRange]) tell the learner when the gauge enters the window.
 */
@Composable
fun HoldGauge(
    onRelease: (progress: Float) -> Unit,
    window: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    fillMillis: Int = 2000,
    label: String = stringResource(Res.string.hold_button),
    mark: Mark = Mark.None,
    enabled: Boolean = true,
) {
    val progress = remember { Animatable(0f) }
    var pressed by remember { mutableStateOf(false) }
    val feedback = rememberFeedback()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    VerdictFeedback(mapOf(VERDICT_KEY to mark))
    LaunchedEffect(window) {
        snapshotFlow { progress.value in window }.distinctUntilChanged().drop(1).collect { inside ->
            if (inside) feedback.play(FeedbackEvent.InRange)
        }
    }

    val bench = KnackTheme.bench
    val fill = markColor(mark, bench.brassButton)
    val gauge =
        GaugeColors(
            track = bench.panel,
            ink = bench.ink,
            window = KnackTheme.feedback.correct,
            fill = fill,
        )
    Column(
        modifier.graphicsLayer { translationX = shakeX.value },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${(progress.value * PERCENT).roundToInt()} %", style = NumericStyle, color = bench.title)
        Canvas(Modifier.fillMaxWidth().height(28.dp)) { drawGauge(progress.value, window, gauge) }
        // The button is a brass coin: it sinks while held.
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        scaleX = if (pressed) PRESSED_SCALE else 1f
                        scaleY = if (pressed) PRESSED_SCALE else 1f
                    }.holdToFill(enabled, progress, fillMillis, onPressedChange = { pressed = it }, onRelease),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val r = size.minDimension / 2
                drawCircle(bench.ink, r)
                drawCircle(if (pressed) bench.brassShadow else bench.brassButton, r - InkWidth.toPx())
                drawCircle(
                    bench.ink.copy(alpha = GROOVE_ALPHA),
                    r - InkWidth.toPx() * GROOVE_INSET,
                    style = Stroke(2.dp.toPx()),
                )
            }
            Text(label, style = KnackTheme.type.button, color = bench.onBrass)
        }
    }
}

private class GaugeColors(
    val track: Color,
    val ink: Color,
    val window: Color,
    val fill: Color,
)

/** While pressed, fills [progress] from 0 to 1 in [fillMillis]; on release reports how full it got. */
@Composable
private fun Modifier.holdToFill(
    enabled: Boolean,
    progress: Animatable<Float, AnimationVector1D>,
    fillMillis: Int,
    onPressedChange: (Boolean) -> Unit,
    onRelease: (Float) -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnRelease by rememberUpdatedState(onRelease)
    return pointerInput(enabled, fillMillis) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown()
            onPressedChange(true)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val filling =
                scope.launch {
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween(fillMillis, easing = LinearEasing))
                }
            waitForUpOrCancellation()
            filling.cancel()
            onPressedChange(false)
            currentOnRelease(progress.value)
        }
    }
}

private fun DrawScope.drawGauge(
    progress: Float,
    window: ClosedFloatingPointRange<Float>,
    colors: GaugeColors,
) {
    val ink = InkWidth.toPx()
    val corner = CornerRadius(size.height / 2)
    drawRoundRect(colors.track, cornerRadius = corner)
    val windowWidth = (window.endInclusive - window.start) * size.width
    drawRect(
        colors.window.copy(alpha = WINDOW_ALPHA),
        Offset(window.start * size.width, 0f),
        Size(windowWidth, size.height),
    )
    drawRoundRect(colors.fill, size = Size(progress * size.width, size.height), cornerRadius = corner)
    // The window's edges go on top of the fill, so the target stays visible while the gauge fills.
    val edge = 3.dp.toPx()
    drawRect(colors.window, Offset(window.start * size.width - edge / 2, 0f), Size(edge, size.height))
    drawRect(colors.window, Offset(window.endInclusive * size.width - edge / 2, 0f), Size(edge, size.height))
    drawRoundRect(colors.ink, cornerRadius = corner, style = Stroke(ink))
}
