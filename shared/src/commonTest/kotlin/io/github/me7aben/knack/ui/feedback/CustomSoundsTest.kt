package io.github.me7aben.knack.ui.feedback

import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.MissingResourceException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CustomSoundsTest {
    private val customCorrect = ToneSynth.wav(listOf(Tone(440.0, 50)))

    @Test
    fun everyEventHasItsOwnFileName() {
        assertEquals("practice-complete", CustomSounds.fileName(FeedbackEvent.PracticeComplete))
        assertEquals("in-range", CustomSounds.fileName(FeedbackEvent.InRange))
        assertEquals("files/sounds/correct.wav", CustomSounds.path(FeedbackEvent.Correct))
        assertEquals(
            FeedbackEvent.entries.size,
            FeedbackEvent.entries
                .map(CustomSounds::path)
                .toSet()
                .size,
        )
    }

    @Test
    fun onlyWavFilesAreTaken() {
        assertTrue(CustomSounds.isWav(customCorrect))
        assertFalse(CustomSounds.isWav("ID3\u0004 not a wav file".encodeToByteArray()), "an MP3 is ignored")
        assertFalse(CustomSounds.isWav(ByteArray(4)))
    }

    @Test
    fun aFileReplacesItsToneAndTheRestStaySynthesized() =
        runTest {
            val files = mapOf(CustomSounds.path(FeedbackEvent.Correct) to customCorrect)
            val custom = CustomSounds.load { path -> files[path] ?: throw MissingResourceException(path) }
            assertEquals(setOf(FeedbackEvent.Correct), custom.keys)
            assertContentEquals(customCorrect, custom.soundFor(FeedbackEvent.Correct))
            assertContentEquals(FeedbackEvent.Error.wav(), custom.soundFor(FeedbackEvent.Error))
        }

    @Test
    fun withNoFilesEverySoundIsSynthesized() =
        runTest {
            assertEquals(emptyMap(), CustomSounds.load { throw MissingResourceException(it) })
        }
}
