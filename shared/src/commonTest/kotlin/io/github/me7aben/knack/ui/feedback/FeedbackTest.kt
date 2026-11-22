package io.github.me7aben.knack.ui.feedback

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class RecordingHaptics : HapticFeedback {
    val played = mutableListOf<HapticFeedbackType>()

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        played += hapticFeedbackType
    }
}

private class RecordingSounds : SoundPlayer {
    val played = mutableListOf<FeedbackEvent>()
    var released = false

    override fun play(event: FeedbackEvent) {
        played += event
    }

    override fun release() {
        released = true
    }
}

private class MemoryStore : SettingsStore {
    val values = mutableMapOf<String, Boolean>()

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = values[key] ?: default

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        values[key] = value
    }
}

class FeedbackTest {
    @Test
    fun everyEventPlaysItsHapticAndSound() {
        val haptics = RecordingHaptics()
        val sounds = RecordingSounds()
        val feedback = Feedback(haptics, sounds) { false }

        FeedbackEvent.entries.forEach(feedback::play)

        assertEquals(FeedbackEvent.entries.map { it.haptic }, haptics.played)
        assertEquals<List<FeedbackEvent>>(FeedbackEvent.entries.toList(), sounds.played)
    }

    @Test
    fun mutingSilencesSoundsButKeepsHaptics() {
        val haptics = RecordingHaptics()
        val sounds = RecordingSounds()
        var muted = true
        val feedback = Feedback(haptics, sounds) { muted }

        feedback.play(FeedbackEvent.Correct)
        muted = false
        feedback.play(FeedbackEvent.Error)

        assertEquals(listOf(HapticFeedbackType.Confirm, HapticFeedbackType.Reject), haptics.played)
        assertEquals(listOf(FeedbackEvent.Error), sounds.played, "only the unmuted event sounds")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theSinkEntryPointReachesListenersEvenWhenMuted() =
        runTest(UnconfinedTestDispatcher()) {
            val feedback = Feedback(RecordingHaptics(), RecordingSounds()) { true }
            val heard = mutableListOf<FeedbackEvent>()
            backgroundScope.launch { feedback.events.collect { heard += it } }

            val sink: FeedbackSink = feedback
            sink.onEvent(FeedbackEvent.StepComplete)
            sink.onEvent(FeedbackEvent.PracticeComplete)

            assertEquals(listOf(FeedbackEvent.StepComplete, FeedbackEvent.PracticeComplete), heard)
        }

    @Test
    fun onlyTickAndInRangeAreOngoing() {
        val ongoing = FeedbackEvent.entries.filter { it.isOngoing }
        assertEquals(listOf(FeedbackEvent.Tick, FeedbackEvent.InRange), ongoing)
        assertTrue(ongoing.all { it.haptic == HapticFeedbackType.SegmentTick })
    }

    @Test
    fun soundMutedSettingStartsOnAndIsRemembered() {
        val store = MemoryStore()
        val first = SoundMutedSetting(store)
        assertFalse(first.state.value, "sounds are on for a fresh install")

        first.set(true)

        assertTrue(first.state.value)
        assertTrue(SoundMutedSetting(store).state.value, "a new launch reads the saved value")
    }
}
