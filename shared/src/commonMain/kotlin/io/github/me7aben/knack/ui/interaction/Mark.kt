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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * How an element is marked after the caller checks the answer. The components never decide
 * correctness themselves: they only draw the marks they receive.
 */
enum class Mark {
    None,
    Correct,
    Critical,
}

private const val SHAKE_STEP_MILLIS = 45
private val ShakeSteps = listOf(14f, -12f, 9f, -6f, 3f, 0f)

/** Short horizontal shake, used when an element is marked [Mark.Critical]. */
internal suspend fun Animatable<Float, AnimationVector1D>.shake() {
    for (x in ShakeSteps) animateTo(x, tween(SHAKE_STEP_MILLIS))
}

/**
 * Plays a haptic verdict when [marks] change: reject if any element became critical, confirm if
 * every changed element became correct. Nothing happens on the first composition.
 */
@Composable
internal fun VerdictHaptics(marks: Map<String, Mark>) {
    val haptic = LocalHapticFeedback.current
    var previous by remember { mutableStateOf(marks) }
    LaunchedEffect(marks) {
        if (marks == previous) return@LaunchedEffect
        val changed = marks.filter { (id, mark) -> previous[id] != mark }.values
        previous = marks
        when {
            Mark.Critical in changed -> haptic.performHapticFeedback(HapticFeedbackType.Reject)
            changed.isNotEmpty() && changed.all { it == Mark.Correct } ->
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        }
    }
}
