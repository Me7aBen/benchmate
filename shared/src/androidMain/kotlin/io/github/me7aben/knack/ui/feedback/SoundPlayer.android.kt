package io.github.me7aben.knack.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File

private const val MAX_STREAMS = 2

/** SoundPool player. The synthesized WAVs are written once to the cache dir, then loaded. */
private class AndroidSoundPlayer(
    context: Context,
) : SoundPlayer {
    private val pool =
        SoundPool
            .Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            ).build()

    private val soundIds: Map<FeedbackEvent, Int> =
        FeedbackEvent.entries.associateWith { event ->
            val file = File(context.cacheDir, "knack-feedback-${event.name.lowercase()}.wav")
            file.writeBytes(event.wav())
            pool.load(file.path, 1)
        }

    override fun play(event: FeedbackEvent) {
        soundIds[event]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    override fun release() = pool.release()
}

@Composable
internal actual fun rememberSoundPlayer(): SoundPlayer {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidSoundPlayer(context) }
}
