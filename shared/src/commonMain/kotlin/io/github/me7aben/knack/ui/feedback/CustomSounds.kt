package io.github.me7aben.knack.ui.feedback

import io.github.me7aben.knack.resources.Res
import org.jetbrains.compose.resources.MissingResourceException

/**
 * Room for sound effects made outside the app (recorded, or generated with an audio tool) to
 * replace the synthesized tones, one file per event:
 * `composeResources/files/sounds/<event>.wav`, where `<event>` is the event name in kebab case
 * (`correct`, `error`, `critical`, `hint`, `step-complete`, `practice-complete`, `tick`, `in-range`).
 *
 * Files must be WAV (PCM): it is the one format every platform player reads, javax.sound on the
 * desktop included. A missing file, or one that is not WAV, keeps the synthesized tone, so the app
 * sounds right with no files at all. Only add sounds the project owns, that are CC0, or that were
 * generated on a paid ElevenLabs plan, and record their source in `licenses/sounds.md`.
 */
internal object CustomSounds {
    const val FOLDER = "files/sounds"

    private const val RIFF = "RIFF"
    private const val WAVE = "WAVE"
    private const val WAVE_OFFSET = 8
    private const val HEADER_BYTES = 12

    /** The file name of [event]'s sound, without the extension. */
    fun fileName(event: FeedbackEvent): String = event.name.replace(Regex("(?<=[a-z])(?=[A-Z])"), "-").lowercase()

    fun path(event: FeedbackEvent): String = "$FOLDER/${fileName(event)}.wav"

    /** True when [bytes] start like a WAV file. */
    fun isWav(bytes: ByteArray): Boolean =
        bytes.size >= HEADER_BYTES &&
            bytes.decodeToString(0, RIFF.length) == RIFF &&
            bytes.decodeToString(WAVE_OFFSET, WAVE_OFFSET + WAVE.length) == WAVE

    /** The custom sounds found with [read]; events without a usable file are left out. */
    suspend fun load(read: suspend (String) -> ByteArray = { Res.readBytes(it) }): Map<FeedbackEvent, ByteArray> =
        FeedbackEvent.entries
            .mapNotNull { event ->
                val bytes =
                    try {
                        read(path(event))
                    } catch (_: MissingResourceException) {
                        null
                    }
                bytes?.takeIf(::isWav)?.let { event to it }
            }.toMap()
}

/** The sound of [event]: its custom file when there is one, else the synthesized tone. */
internal fun Map<FeedbackEvent, ByteArray>.soundFor(event: FeedbackEvent): ByteArray = this[event] ?: event.wav()
