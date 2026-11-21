package io.github.me7aben.knack.ui.buddy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.Feedback
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import kotlinx.coroutines.delay

private const val BLINK_CYCLE_MILLIS = 3_200
private const val BLINK_START_MILLIS = 3_000
private const val BLINK_CLOSED_MILLIS = 3_080
private const val CLOSED_EYES = 0.1f
private const val BREATH_MILLIS = 1_800
private const val BREATH_PIXELS = 3f
private const val PULSE_MILLIS = 900
private const val JUMP_PIXELS = 22f
private const val JUMP_UP_MILLIS = 140
private const val TREMBLE_STEP_MILLIS = 45
private const val TREMBLE_PIXELS = 5f
private const val ALARMED_TREMBLE_PIXELS = 9f
private const val TREMBLE_STEPS = 6
private const val ALARMED_TREMBLE_STEPS = 12

/**
 * Follows the feedback events of [feedback] and moves the buddy's [BuddyState] machine, letting each
 * mood fade back to calm after its time.
 */
@Composable
fun rememberBuddyState(feedback: Feedback = rememberFeedback()): State<BuddyState> {
    val state = remember { mutableStateOf(BuddyState()) }
    LaunchedEffect(feedback) {
        feedback.events.collect { state.value = state.value.react(it) }
    }
    val current = state.value
    LaunchedEffect(current.serial, current.mood) {
        val hold = current.holdMillis ?: return@LaunchedEffect
        delay(hold)
        state.value = state.value.settle()
    }
    return state
}

/**
 * The bench buddy: a small multimeter with a face that reacts to the practice. It blinks, breathes
 * while calm, jumps when happy or celebrating, trembles when worried (harder after a critical
 * mistake) and shows a light bulb with a hint. Screen readers hear its mood.
 */
@Composable
fun BenchBuddy(
    state: BuddyState,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val pose = poseFor(state)
    val loop = rememberInfiniteTransition()
    val blink by loop.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                keyframes {
                    durationMillis = BLINK_CYCLE_MILLIS
                    1f at BLINK_START_MILLIS
                    CLOSED_EYES at BLINK_CLOSED_MILLIS
                },
            ),
    )
    val breath by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(BREATH_MILLIS), RepeatMode.Reverse))
    val pulse by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearEasing)))
    val jump = remember { Animatable(0f) }
    val tremble = remember { Animatable(0f) }

    LaunchedEffect(state.serial) {
        when (state.mood) {
            Mood.Happy, Mood.Celebrating -> repeat(if (state.mood == Mood.Celebrating) 2 else 1) { jump.hop() }
            Mood.Worried -> tremble.shiver(state.alarmed)
            Mood.Calm, Mood.Hinting -> Unit
        }
    }

    Canvas(
        modifier
            .size(160.dp)
            .semantics {
                contentDescription?.let { this.contentDescription = it }
                stateDescription = state.mood.name.lowercase()
            }.graphicsLayer {
                translationX = tremble.value
                translationY = jump.value + if (state.mood == Mood.Calm) -breath * BREATH_PIXELS else 0f
            },
    ) {
        drawBuddy(pose, BuddyMotion(blink = blink, pulse = pulse))
    }
}

private suspend fun Animatable<Float, *>.hop() {
    animateTo(-JUMP_PIXELS, tween(JUMP_UP_MILLIS))
    animateTo(0f, spring(dampingRatio = 0.45f))
}

private suspend fun Animatable<Float, *>.shiver(alarmed: Boolean) {
    val amplitude = if (alarmed) ALARMED_TREMBLE_PIXELS else TREMBLE_PIXELS
    repeat(if (alarmed) ALARMED_TREMBLE_STEPS else TREMBLE_STEPS) { i ->
        animateTo(if (i % 2 == 0) amplitude else -amplitude, tween(TREMBLE_STEP_MILLIS))
    }
    animateTo(0f, tween(TREMBLE_STEP_MILLIS))
}
