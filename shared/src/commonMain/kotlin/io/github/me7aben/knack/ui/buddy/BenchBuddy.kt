package io.github.me7aben.knack.ui.buddy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.me7aben.knack.ui.feedback.Feedback
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.atkinsonHyperlegible
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val BREATH_MILLIS = 2_640
private const val BREATH_AMOUNT = 0.018f
private const val BLINK_MIN_MILLIS = 2_200L
private const val BLINK_MAX_MILLIS = 5_200L
private const val BLINK_HALF_MILLIS = 80
private const val SPRING_DAMPING = 0.48f
private const val SPRING_STIFFNESS = 260f
private const val JUMP_PIXELS = 18f
private const val JUMP_UP_MILLIS = 140
private const val TREMBLE_STEP_MILLIS = 45
private const val TREMBLE_PIXELS = 4f
private const val TREMBLE_STEPS = 6
private val BELLY_SIZE = 24.sp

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
 * The bench buddy, designed by Benjamín Pareja: one soft orange mass with no mouth and two eyes
 * with purple and lime rings. Its face follows [state] by rule ([expressionFor]); every change of
 * shape is a spring, it breathes, blinks, hops when it celebrates and shivers when worried.
 *
 * [belly] overrides the short sign on its belly (default: [bellyFor]). [gaze] makes the pupils look
 * at something, from (-1, -1) top left to (1, 1) bottom right, e.g. a dragged wire. Screen readers
 * hear its expression.
 */
@Composable
fun BenchBuddy(
    state: BuddyState,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    belly: BellyGlyph? = bellyFor(state),
    gaze: Offset? = null,
) {
    val expression = expressionFor(state)
    val shape = rememberSpringShape(expression.shape)
    val breathing = rememberInfiniteTransition()
    val phase =
        breathing.animateFloat(
            initialValue = 0f,
            targetValue = 2 * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(BREATH_MILLIS, easing = LinearEasing)),
        )
    val blink = rememberBlink()
    val jump = remember { Animatable(0f) }
    val tremble = remember { Animatable(0f) }
    LaunchedEffect(state.serial) {
        when (expression) {
            Expression.Party -> repeat(2) { jump.hop() }
            Expression.Happy -> jump.hop()
            Expression.Worried -> tremble.shiver()
            else -> Unit
        }
    }
    val bellyText = rememberBellyText(belly)

    Canvas(
        modifier
            .size(width = 140.dp, height = 134.dp)
            .semantics {
                contentDescription?.let { this.contentDescription = it }
                stateDescription = expression.name.lowercase()
            }.graphicsLayer {
                translationX = tremble.value
                translationY = jump.value
            },
    ) {
        val breath = 1 + sin(phase.value) * BREATH_AMOUNT
        val now = shape.value
        val breathing = now.copy(ry = now.ry * breath, cy = now.cy + (1 - breath) * now.ry)
        val looking = gaze?.let { breathing.copy(gazeX = it.x.coerceIn(-1f, 1f), gazeY = it.y.coerceIn(-1f, 1f)) }
        drawBuddy(
            looking ?: breathing,
            BuddyFrame(
                blink = blink.value,
                belly = belly,
                bellyText = bellyText,
                sparkles = expression == Expression.Party,
                sweat = expression == Expression.Worried,
            ),
        )
    }
}

/** Blinks now and then, at random, like a living thing: 0 open, 1 closed. */
@Composable
private fun rememberBlink(): State<Float> {
    val blink = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(BLINK_MIN_MILLIS, BLINK_MAX_MILLIS))
            blink.animateTo(1f, tween(BLINK_HALF_MILLIS))
            blink.animateTo(0f, tween(BLINK_HALF_MILLIS))
        }
    }
    return blink.asState()
}

/** The belly sign laid out once, in the app's font. */
@Composable
private fun rememberBellyText(belly: BellyGlyph?): TextLayoutResult? {
    val measurer = rememberTextMeasurer()
    val family = atkinsonHyperlegible()
    return remember(belly, family) {
        (belly as? BellyGlyph.Sign)?.let {
            measurer.measure(
                it.text,
                TextStyle(fontFamily = family, fontSize = BELLY_SIZE, fontWeight = FontWeight.Bold, color = BellyInk),
            )
        }
    }
}

/**
 * Blends every number of the shape towards [target] with one bouncy spring. A new target while
 * moving starts from wherever the buddy is, so there are no jumps.
 */
@Composable
private fun rememberSpringShape(target: BuddyShape): State<BuddyShape> {
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target == to) return@LaunchedEffect
        from = from.lerp(to, progress.value)
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = SPRING_DAMPING, stiffness = SPRING_STIFFNESS))
    }
    return remember { derivedStateOf { from.lerp(to, progress.value) } }
}

private suspend fun Animatable<Float, *>.hop() {
    animateTo(-JUMP_PIXELS, tween(JUMP_UP_MILLIS))
    animateTo(0f, spring(dampingRatio = 0.45f))
}

private suspend fun Animatable<Float, *>.shiver() {
    repeat(TREMBLE_STEPS) { i ->
        animateTo(if (i % 2 == 0) TREMBLE_PIXELS else -TREMBLE_PIXELS, tween(TREMBLE_STEP_MILLIS))
    }
    animateTo(0f, tween(TREMBLE_STEP_MILLIS))
}
