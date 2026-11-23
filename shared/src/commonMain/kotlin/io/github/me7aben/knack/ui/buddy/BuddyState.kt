package io.github.me7aben.knack.ui.buddy

import androidx.compose.runtime.Immutable
import io.github.me7aben.knack.ui.feedback.FeedbackEvent

/** What the bench buddy feels. Every mood but [Calm] fades back to calm after a while. */
enum class Mood {
    Calm,
    Happy,
    Worried,
    Celebrating,
    Hinting,
}

private const val STREAK_TO_CELEBRATE = 3
private const val HAPPY_MILLIS = 1_500L
private const val CELEBRATING_MILLIS = 3_000L
private const val HINTING_MILLIS = 4_000L
private const val WORRIED_MILLIS = 2_000L
private const val ALARMED_MILLIS = 3_000L

/**
 * The buddy's state machine. It only follows rules (no AI): each [FeedbackEvent] moves it to a mood,
 * and [settle] takes it back to calm when the mood's time is up.
 *
 * - Correct: happy; every [STREAK_TO_CELEBRATE] right answers in a row, a short celebration.
 * - Step complete: happy. Practice complete: celebrating.
 * - Error: worried, and the streak starts over. Critical: worried and alarmed (it trembles harder).
 * - Hint: hinting (a light bulb), the streak is kept.
 *
 * [serial] changes on every event, so the same mood twice in a row still replays its animation.
 * [focused] is set from outside (e.g. while a critical step is on screen) and only changes how the
 * calm buddy looks; events keep working the same.
 */
@Immutable
data class BuddyState(
    val mood: Mood = Mood.Calm,
    val streak: Int = 0,
    val alarmed: Boolean = false,
    val serial: Int = 0,
    val focused: Boolean = false,
) {
    /** How long the current mood lasts before [settle]; null while calm. */
    val holdMillis: Long?
        get() =
            when (mood) {
                Mood.Calm -> null
                Mood.Happy -> HAPPY_MILLIS
                Mood.Celebrating -> CELEBRATING_MILLIS
                Mood.Hinting -> HINTING_MILLIS
                Mood.Worried -> if (alarmed) ALARMED_MILLIS else WORRIED_MILLIS
            }

    fun react(event: FeedbackEvent): BuddyState =
        when (event) {
            FeedbackEvent.Correct -> {
                val streak = streak + 1
                next(if (streak % STREAK_TO_CELEBRATE == 0) Mood.Celebrating else Mood.Happy, streak)
            }
            FeedbackEvent.StepComplete -> next(Mood.Happy, streak)
            FeedbackEvent.PracticeComplete -> next(Mood.Celebrating, streak)
            FeedbackEvent.Error -> next(Mood.Worried, streak = 0)
            FeedbackEvent.Critical -> next(Mood.Worried, streak = 0, alarmed = true)
            FeedbackEvent.Hint -> next(Mood.Hinting, streak)
            FeedbackEvent.Tick, FeedbackEvent.InRange -> this // Ongoing interaction, not a verdict.
        }

    /** Focused while the learner works on a step that asks for it; calm otherwise. */
    fun focus(on: Boolean): BuddyState = copy(focused = on)

    /** Back to calm, keeping the streak. */
    fun settle(): BuddyState = copy(mood = Mood.Calm, alarmed = false)

    private fun next(
        mood: Mood,
        streak: Int,
        alarmed: Boolean = false,
    ) = BuddyState(mood, streak, alarmed, serial + 1, focused)
}
