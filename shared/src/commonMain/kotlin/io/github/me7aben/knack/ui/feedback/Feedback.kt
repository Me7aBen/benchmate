package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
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

/** The platform sound player (SoundPool, AVAudioPlayer or javax.sound), released with the composition. */
@Composable
internal expect fun rememberSoundPlayer(): SoundPlayer

/**
 * Turns a [FeedbackEvent] into a haptic and, unless muted, a short sound. Get it with
 * [rememberFeedback]; screens call [play], the interaction components call it on verdicts, and
 * [events] lets others react to the same events.
 */
@Stable
class Feedback internal constructor(
    private val haptic: HapticFeedback,
    private val sounds: SoundPlayer,
    private val isMuted: () -> Boolean,
) {
    private val played =
        MutableSharedFlow<FeedbackEvent>(
            extraBufferCapacity = EVENT_BUFFER,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    /** Every event played, for whoever wants to react to it too (e.g. the bench buddy). */
    val events: SharedFlow<FeedbackEvent> = played.asSharedFlow()

    fun play(event: FeedbackEvent) {
        haptic.performHapticFeedback(event.haptic)
        if (!isMuted()) sounds.play(event)
        played.tryEmit(event)
    }
}

private const val EVENT_BUFFER = 16

private val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }

/** Provides sound and haptic feedback to [content]. [muted] silences sounds; haptics stay. */
@Composable
fun ProvideFeedback(
    muted: Boolean,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val sounds = rememberSoundPlayer()
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val currentMuted = rememberUpdatedState(muted)
    val feedback = remember(haptic, sounds) { Feedback(haptic, sounds) { currentMuted.value } }
    CompositionLocalProvider(LocalFeedback provides feedback, content = content)
}

/** The feedback from the nearest [ProvideFeedback]; without one, haptics only. */
@Composable
fun rememberFeedback(): Feedback {
    val provided = LocalFeedback.current
    val haptic = LocalHapticFeedback.current
    return provided ?: remember(haptic) { Feedback(haptic, SilentSoundPlayer) { true } }
}
