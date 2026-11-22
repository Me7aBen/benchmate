package io.github.me7aben.knack.ui.feedback

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Something the learner should feel and hear right away. */
enum class FeedbackEvent {
    /** A right answer. */
    Correct,

    /** A wrong answer that can be retried. */
    Error,

    /** A mistake on a safety-critical step. */
    Critical,

    /** A hint was shown. */
    Hint,

    /** A step was finished. */
    StepComplete,

    /** The whole practice was finished. */
    PracticeComplete,

    /**
     * An interaction in progress moved one notch: a dial notch passed, a dragged item snapped or
     * swapped places, a zone was hit. Frequent, so its sound is a faint click.
     */
    Tick,

    /** An interaction in progress entered its target range, e.g. a hold gauge reached its window. */
    InRange,
    ;

    /** True for events fired while an interaction is still going on ([Tick], [InRange]), not verdicts. */
    val isOngoing: Boolean get() = this == Tick || this == InRange
}

internal val FeedbackEvent.haptic: HapticFeedbackType
    get() =
        when (this) {
            FeedbackEvent.Correct,
            FeedbackEvent.StepComplete,
            FeedbackEvent.PracticeComplete,
            -> HapticFeedbackType.Confirm
            FeedbackEvent.Error, FeedbackEvent.Critical -> HapticFeedbackType.Reject
            FeedbackEvent.Hint -> HapticFeedbackType.ContextClick
            FeedbackEvent.Tick, FeedbackEvent.InRange -> HapticFeedbackType.SegmentTick
        }

// Notes (Hz): A6 1760.0, D6 1174.66.
private val TickTones = listOf(Tone(1760.0, 12, volume = 0.12))
private val InRangeTones = listOf(Tone(1174.66, 40, volume = 0.2))

// Notes (Hz): C5 523.25, E5 659.25, G5 783.99, B5 987.77, C6 1046.5, E6 1318.5, G3 196.0, A#3 233.08, D#4 311.13.
private val CorrectTones = listOf(Tone(659.25, 70), Tone(987.77, 120))
private val ErrorTones = listOf(Tone(311.13, 90, gapMillis = 30), Tone(233.08, 150))
private val CriticalTones =
    listOf(
        Tone(196.0, 110, gapMillis = 40, volume = 0.22, wave = Wave.Square),
        Tone(196.0, 110, gapMillis = 40, volume = 0.22, wave = Wave.Square),
        Tone(196.0, 220, volume = 0.22, wave = Wave.Square),
    )
private val HintTones = listOf(Tone(1318.5, 70, volume = 0.25))
private val StepCompleteTones = listOf(Tone(523.25, 70), Tone(659.25, 70), Tone(783.99, 150))
private val PracticeCompleteTones =
    listOf(Tone(523.25, 90), Tone(659.25, 90), Tone(783.99, 90), Tone(1046.5, 320))

internal val FeedbackEvent.tones: List<Tone>
    get() =
        when (this) {
            FeedbackEvent.Correct -> CorrectTones
            FeedbackEvent.Error -> ErrorTones
            FeedbackEvent.Critical -> CriticalTones
            FeedbackEvent.Hint -> HintTones
            FeedbackEvent.StepComplete -> StepCompleteTones
            FeedbackEvent.PracticeComplete -> PracticeCompleteTones
            FeedbackEvent.Tick -> TickTones
            FeedbackEvent.InRange -> InRangeTones
        }

/** The event's sound as a WAV file. */
internal fun FeedbackEvent.wav(): ByteArray = ToneSynth.wav(tones)
