package io.github.me7aben.knack.coach

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** Where a coaching hint was written. */
enum class HintSource {
    /** By a model on the device itself, with no network. */
    OnDevice,

    /** By a model in the cloud. */
    Cloud,
}

/** A hint written by a model, and where it was written. */
data class CoachHint(
    val text: String,
    val source: HintSource,
)

/**
 * Writes a short hint about a mistake that the engine already found. The coach never decides what is
 * wrong: it only puts the engine's [MistakeFacts] into friendlier words. Platforms plug in a model;
 * without one the practice panel keeps the text it builds from the package data.
 */
fun interface HintCoach {
    /** A hint for [facts], or null when the coach cannot write one (no model, offline, quota…). */
    suspend fun hint(facts: MistakeFacts): CoachHint?

    companion object {
        /** No model: every hint is null, so the panel shows the rule-based text. */
        val None: HintCoach = HintCoach { null }
    }
}

/** The coach of the running app; [HintCoach.None] unless the platform provides a model. */
val LocalHintCoach = staticCompositionLocalOf { HintCoach.None }

/**
 * How long the panel waits for a hint before keeping the rule-based text. Generous on purpose: the
 * rule-based text is already on screen, and a first cloud call also fetches its App Check token.
 */
const val COACH_TIMEOUT_MILLIS = 15_000L

/**
 * Asks the coach for a hint and keeps it only if [CoachGuard] accepts it. Any failure, a timeout or
 * a rejected answer gives null, so a model problem never reaches the learner.
 */
suspend fun HintCoach.checkedHint(
    facts: MistakeFacts,
    timeoutMillis: Long = COACH_TIMEOUT_MILLIS,
): CoachHint? {
    val hint =
        runCatching { withTimeoutOrNull(timeoutMillis) { hint(facts) } }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull() ?: return null
    return CoachGuard.accept(facts, hint.text)?.let { hint.copy(text = it) }
}
