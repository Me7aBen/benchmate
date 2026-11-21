package io.github.me7aben.knack.ui.buddy

import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BuddyStateTest {
    private fun BuddyState.after(vararg events: FeedbackEvent) =
        events.fold(this) { state, event -> state.react(event) }

    @Test
    fun startsCalmWithNothingToWaitFor() {
        val state = BuddyState()
        assertEquals(Mood.Calm, state.mood)
        assertNull(state.holdMillis)
    }

    @Test
    fun aRightAnswerMakesItHappyAndEveryThirdInARowCelebrates() {
        val one = BuddyState().after(FeedbackEvent.Correct)
        assertEquals(Mood.Happy, one.mood)
        assertEquals(1, one.streak)
        val three = one.after(FeedbackEvent.Correct, FeedbackEvent.Correct)
        assertEquals(Mood.Celebrating, three.mood)
        assertEquals(Mood.Happy, three.after(FeedbackEvent.Correct).mood)
    }

    @Test
    fun aMistakeWorriesItAndResetsTheStreak() {
        val state = BuddyState().after(FeedbackEvent.Correct, FeedbackEvent.Correct, FeedbackEvent.Error)
        assertEquals(Mood.Worried, state.mood)
        assertEquals(0, state.streak)
        assertFalse(state.alarmed)
        assertEquals(Mood.Happy, state.after(FeedbackEvent.Correct).mood, "the streak really started over")
    }

    @Test
    fun aCriticalMistakeAlarmsItForLonger() {
        val error = BuddyState().after(FeedbackEvent.Error)
        val critical = BuddyState().after(FeedbackEvent.Critical)
        assertTrue(critical.alarmed)
        assertTrue(critical.holdMillis!! > error.holdMillis!!)
    }

    @Test
    fun aHintKeepsTheStreak() {
        val state = BuddyState().after(FeedbackEvent.Correct, FeedbackEvent.Correct, FeedbackEvent.Hint)
        assertEquals(Mood.Hinting, state.mood)
        assertEquals(2, state.streak)
        assertEquals(Mood.Celebrating, state.after(FeedbackEvent.Correct).mood)
    }

    @Test
    fun finishingStepsAndPracticesCheersIt() {
        assertEquals(Mood.Happy, BuddyState().after(FeedbackEvent.StepComplete).mood)
        assertEquals(Mood.Celebrating, BuddyState().after(FeedbackEvent.PracticeComplete).mood)
    }

    @Test
    fun settlingGoesBackToCalmAndKeepsTheStreak() {
        val settled = BuddyState().after(FeedbackEvent.Correct, FeedbackEvent.Critical, FeedbackEvent.Correct).settle()
        assertEquals(Mood.Calm, settled.mood)
        assertFalse(settled.alarmed)
        assertEquals(1, settled.streak)
    }

    @Test
    fun everyEventReplaysTheAnimationEvenWithTheSameMood() {
        val first = BuddyState().after(FeedbackEvent.StepComplete)
        val second = first.after(FeedbackEvent.StepComplete)
        assertEquals(first.mood, second.mood)
        assertTrue(second.serial > first.serial)
    }

    @Test
    fun posesMatchTheMood() {
        assertTrue(poseFor(BuddyState(Mood.Hinting)).bulb)
        assertTrue(poseFor(BuddyState(Mood.Worried)).sweat)
        assertEquals(Mouth.Oh, poseFor(BuddyState(Mood.Worried, alarmed = true)).mouth)
        val party = poseFor(BuddyState(Mood.Celebrating))
        assertTrue(party.sparkles && party.leftArm > 90f && party.rightArm > 90f, "arms up when celebrating")
        assertFalse(poseFor(BuddyState()).let { it.bulb || it.sweat || it.sparkles }, "calm has no extras")
    }
}
