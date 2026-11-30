package io.github.me7aben.knack.coach

/** Which way a value or a release missed its window. */
enum class Direction {
    ValueTooLow,
    ValueTooHigh,
    ReleasedTooEarly,
    ReleasedTooLate,
}

/**
 * What the engine knows for certain about a wrong answer, in the learner's language. This is all a
 * coach gets: it rewrites these facts, it does not look at the answer itself.
 */
data class MistakeFacts(
    /** The procedure title. */
    val procedure: String,
    /** The instruction of the step. */
    val instruction: String,
    /** True when the step is safety-critical. */
    val critical: Boolean,
    /** Wrong answers on this step so far, this one included. */
    val attempt: Int,
    /**
     * The names of the elements the learner got wrong, as the learner sees them: placed in the wrong
     * spot, missing, or tapped by mistake. In position order when the step has positions.
     */
    val wrongItems: List<String>,
    /** Where each wrong element sits now ("position 1: Blue"), for steps with positions. */
    val wrongPlaces: List<String> = emptyList(),
    /** For values and holds: which way the answer missed; null for the other steps. */
    val direction: Direction? = null,
    /** What the panel already says about the mistake, built from the package data. */
    val explanation: String,
    /** The step's own hint, written by the procedure author: true background the coach may use. */
    val reference: String? = null,
    /** "en" or "es". */
    val language: String,
)
