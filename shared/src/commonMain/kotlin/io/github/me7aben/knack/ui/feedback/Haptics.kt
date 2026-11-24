package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The buzzes the app uses. Each platform plays them with its own generator: on iOS the notification
 * generator for [Success], [Warning] and [Failure], the impact generator for [Light] and [Medium],
 * and the selection generator for [Selection].
 */
enum class Haptic {
    /** A right answer or a finished step. */
    Success,

    /** A wrong answer that can be retried. */
    Warning,

    /** A mistake on a safety-critical step. */
    Failure,

    /** A light tap: a notch, a hint. */
    Light,

    /** A firmer tap: a gauge entering its window, the crimper closing. */
    Medium,

    /** A part picked up or snapped into place, a box ticked. */
    Selection,
}

/** Plays a [Haptic] on this device. */
fun interface Haptics {
    fun perform(haptic: Haptic)
}

internal object NoHaptics : Haptics {
    override fun perform(haptic: Haptic) = Unit
}

/** The device's own haptics; a no-op where there are none (desktop). */
@Composable
internal expect fun rememberPlatformHaptics(): Haptics

internal val LocalHaptics = staticCompositionLocalOf<Haptics?> { null }

/**
 * The haptics to use: the ones [ProvideFeedback] set up (silent when vibration is off in the
 * settings), else the device's own.
 */
@Composable
fun rememberHaptics(): Haptics = LocalHaptics.current ?: rememberPlatformHaptics()

/** The one table from feedback events to haptics. Sound being muted never changes it. */
internal val FeedbackEvent.haptic: Haptic
    get() =
        when (this) {
            FeedbackEvent.Correct, FeedbackEvent.StepComplete, FeedbackEvent.PracticeComplete -> Haptic.Success
            FeedbackEvent.Error -> Haptic.Warning
            FeedbackEvent.Critical -> Haptic.Failure
            FeedbackEvent.Hint, FeedbackEvent.Tick -> Haptic.Light
            FeedbackEvent.InRange -> Haptic.Medium
        }
