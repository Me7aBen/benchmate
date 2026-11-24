package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Plays a platform sound for a [FeedbackEvent]. */
internal interface SoundPlayer {
    fun play(event: FeedbackEvent)

    fun release()
}

internal object SilentSoundPlayer : SoundPlayer {
    override fun play(event: FeedbackEvent) = Unit

    override fun release() = Unit
}

/**
 * The platform sound player (SoundPool, AVAudioPlayer or javax.sound), released with the
 * composition. [custom] are the sound files that replace synthesized tones (see [CustomSounds]).
 */
@Composable
internal expect fun rememberSoundPlayer(custom: Map<FeedbackEvent, ByteArray>): SoundPlayer

/**
 * The single entry point for feedback events. Anything that is not a composable (for example the
 * practice engine, which stays free of Compose) talks to the feedback layer through this.
 *
 * The practice screen gets a sink with `rememberFeedback()` and, after each `reduce`, sends what
 * changed:
 * - a hint was revealed → [FeedbackEvent.Hint]
 * - a step was finished → [FeedbackEvent.StepComplete]
 * - the procedure was finished → [FeedbackEvent.PracticeComplete]
 * - a wrong answer that does not show up as a widget mark → [FeedbackEvent.Error]
 *
 * Right and critical verdicts already sound when the screen passes a `Mark` to an interaction
 * component (see `VerdictFeedback`), so the engine must not send [FeedbackEvent.Correct] or
 * [FeedbackEvent.Critical] for those again. The components send [FeedbackEvent.Tick] and
 * [FeedbackEvent.InRange] themselves.
 */
fun interface FeedbackSink {
    fun onEvent(event: FeedbackEvent)
}

/**
 * Turns a [FeedbackEvent] into a haptic and, unless muted, a short sound. Get it with
 * [rememberFeedback]; screens call [play] (or [onEvent]), the interaction components call it on
 * verdicts and while they are being used, and [events] lets others react to the same events.
 */
@Stable
class Feedback internal constructor(
    private val haptics: Haptics,
    private val sounds: SoundPlayer,
    private val isMuted: () -> Boolean,
) : FeedbackSink {
    private val played =
        MutableSharedFlow<FeedbackEvent>(
            extraBufferCapacity = EVENT_BUFFER,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    /** Every event played, for whoever wants to react to it too (e.g. the bench buddy). */
    val events: SharedFlow<FeedbackEvent> = played.asSharedFlow()

    fun play(event: FeedbackEvent) {
        haptics.perform(event.haptic)
        if (!isMuted()) sounds.play(event)
        played.tryEmit(event)
    }

    override fun onEvent(event: FeedbackEvent) = play(event)
}

private const val EVENT_BUFFER = 16

private val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }

/**
 * Provides sound and haptic feedback to [content]. [muted] silences sounds; haptics stay (and keep
 * working with the phone on silent). [vibrate] false turns the haptics off, here and for every
 * [rememberHaptics] below. To let the teacher mute phones during a live class, pass
 * `muted = soundMuted || mutedByTeacher`.
 */
@Composable
fun ProvideFeedback(
    muted: Boolean,
    vibrate: Boolean = true,
    content: @Composable () -> Unit,
) {
    val device = rememberPlatformHaptics()
    val haptics = if (vibrate) device else NoHaptics
    var custom by remember { mutableStateOf(emptyMap<FeedbackEvent, ByteArray>()) }
    LaunchedEffect(Unit) { custom = CustomSounds.load() }
    val sounds = rememberSoundPlayer(custom)
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val currentMuted = rememberUpdatedState(muted)
    val feedback = remember(haptics, sounds) { Feedback(haptics, sounds) { currentMuted.value } }
    CompositionLocalProvider(LocalFeedback provides feedback, LocalHaptics provides haptics, content = content)
}

/** The feedback from the nearest [ProvideFeedback]; without one, haptics only. */
@Composable
fun rememberFeedback(): Feedback {
    val provided = LocalFeedback.current
    val haptics = rememberHaptics()
    return provided ?: remember(haptics) { Feedback(haptics, SilentSoundPlayer) { true } }
}
