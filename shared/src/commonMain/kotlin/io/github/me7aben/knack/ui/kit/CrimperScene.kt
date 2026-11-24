package io.github.me7aben.knack.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.crimper_click
import io.github.me7aben.knack.resources.crimper_description
import io.github.me7aben.knack.resources.crimper_die
import io.github.me7aben.knack.resources.crimper_too_hard
import io.github.me7aben.knack.resources.crimper_too_soft
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.VerdictFeedback
import io.github.me7aben.knack.ui.interaction.isMistake
import io.github.me7aben.knack.ui.interaction.shake
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import io.github.me7aben.knack.ui.kit.CrimperGeometry as C

private const val VERDICT_KEY = "crimper"
private const val PERCENT = 100

/**
 * A crimping tool to squeeze: drag the brass knob on the right handle toward the other handle and
 * the gauge needle follows; let go inside the green CLICK [window]. [onRelease] gets how squeezed
 * the tool was (0 open … 1 fully closed), the same fraction a hold gauge reports, so the step is
 * checked the same way. A touch that barely moves the knob is not reported. [mark] shakes the tool
 * on a mistake.
 */
@Composable
fun CrimperScene(
    window: ClosedFloatingPointRange<Float>,
    onRelease: (Float) -> Unit,
    modifier: Modifier = Modifier,
    mark: Mark = Mark.None,
    enabled: Boolean = true,
) {
    val fraction = remember { mutableFloatStateOf(0f) }
    val squeezing = remember { mutableStateOf(false) }
    val currentOnRelease by rememberUpdatedState(onRelease)
    val feedback = rememberFeedback()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    VerdictFeedback(mapOf(VERDICT_KEY to mark))
    LaunchedEffect(window) {
        snapshotFlow { fraction.floatValue in window }.distinctUntilChanged().drop(1).collect { inside ->
            if (inside) feedback.play(FeedbackEvent.InRange)
        }
    }
    val labels =
        CrimperLabels(
            stringResource(Res.string.crimper_click),
            stringResource(Res.string.crimper_too_soft),
            stringResource(Res.string.crimper_too_hard),
            stringResource(Res.string.crimper_die),
        )
    val description = stringResource(Res.string.crimper_description, (fraction.floatValue * PERCENT).roundToInt())
    val text = rememberTextMeasurer()

    Canvas(
        modifier
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(fraction.floatValue, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        fraction.floatValue = target.coerceIn(0f, 1f)
                        currentOnRelease(fraction.floatValue)
                        true
                    }
                }
            }.squeezing(enabled, fraction, squeezing) { currentOnRelease(it) },
    ) {
        val (scale, offset) = C.fit(size)
        withTransform({
            translate(offset.x + shakeX.value * scale, offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawHandles(fraction.floatValue)
            drawHead(text, labels.die, mark)
            drawGauge(fraction.floatValue, window, text, labels)
            drawKnob(fraction.floatValue, squeezing.value)
        }
    }
}

/**
 * Grabs the knob where the finger (or mouse) goes down, turns the horizontal drag into the squeeze
 * [fraction] and reports it on release, unless the knob barely moved.
 */
@Composable
private fun Modifier.squeezing(
    enabled: Boolean,
    fraction: MutableFloatState,
    squeezing: MutableState<Boolean>,
    onRelease: (Float) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown()
            val (scale, offset) = C.fit(size.toSize())
            val start = (down.position - offset) / scale
            if (!C.grabsKnob(start, 0f) && !C.grabsKnob(start, fraction.floatValue)) return@awaitEachGesture
            down.consume()
            squeezing.value = true
            fraction.floatValue = 0f
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            var dragged = 0f
            drag(down.id) { change ->
                dragged += change.positionChange().x / scale
                fraction.floatValue = C.fraction(dragged)
                change.consume()
            }
            if (fraction.floatValue >= C.MIN_REPORTED) onRelease(fraction.floatValue)
            squeezing.value = false
        }
    }
}
