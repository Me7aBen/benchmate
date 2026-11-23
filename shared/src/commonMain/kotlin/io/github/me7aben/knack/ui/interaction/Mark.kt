package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback

/**
 * How an element is marked after the caller checks the answer. The components never decide
 * correctness themselves: they only draw the marks they receive.
 */
enum class Mark {
    None,
    Correct,

    /** A common mistake that can be fixed: orange outline and a warning triangle, never a fill. */
    Wrong,

    /** A mistake on a safety-critical step: a filled red badge with a shield. */
    Critical,
}

/** Whether the element shakes when it gets this mark. */
internal val Mark.isMistake: Boolean
    get() = this == Mark.Wrong || this == Mark.Critical

private const val SHAKE_STEP_MILLIS = 45
private val ShakeSteps = listOf(14f, -12f, 9f, -6f, 3f, 0f)

/** Short horizontal shake, used when an element is marked as a mistake ([Mark.isMistake]). */
internal suspend fun Animatable<Float, AnimationVector1D>.shake() {
    for (x in ShakeSteps) animateTo(x, tween(SHAKE_STEP_MILLIS))
}

/**
 * Plays a verdict through the feedback layer when [marks] change: [FeedbackEvent.Critical] if any
 * element became critical, [FeedbackEvent.Error] if any became wrong, [FeedbackEvent.Correct] if
 * every changed element became correct.
 * Nothing happens on the first composition.
 */
@Composable
internal fun VerdictFeedback(marks: Map<String, Mark>) {
    val feedback = rememberFeedback()
    var previous by remember { mutableStateOf(marks) }
    LaunchedEffect(marks) {
        if (marks == previous) return@LaunchedEffect
        val changed = marks.filter { (id, mark) -> previous[id] != mark }.values
        previous = marks
        when {
            Mark.Critical in changed -> feedback.play(FeedbackEvent.Critical)
            Mark.Wrong in changed -> feedback.play(FeedbackEvent.Error)
            changed.isNotEmpty() && changed.all { it == Mark.Correct } -> feedback.play(FeedbackEvent.Correct)
        }
    }
}
