package io.github.me7aben.knack.engine

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class EngineTest {
    private val twoSteps = Fixtures.procedure(listOf(Fixtures.order, Fixtures.hold))
    private val rightOrder = Answer.Ordered(listOf("a", "b", "c"))
    private val wrongOrder = Answer.Ordered(listOf("c", "b", "a"))

    private fun started(
        at: Long = 1_000,
        mode: Mode = Mode.Practice,
    ) = Engine.reduce(Engine.newPractice(twoSteps, mode), PracticeAction.Start(at))

    /** Answers the current step (or "none" when there is no current step). */
    private fun PracticeState.submit(
        answer: Answer,
        at: Long,
    ) = Engine.reduce(this, PracticeAction.Submit(currentStep?.id ?: "none", answer, at))

    private fun PracticeState.hint(at: Long = 0) = Engine.reduce(this, PracticeAction.ShowHint(at))

    @Test
    fun startGoesToTheFirstStep() {
        val state = started(at = 1_000)
        assertEquals(Status.InProgress, state.status)
        assertEquals(0, state.stepIndex)
        assertEquals(1_000, state.startedAtMillis)
        assertEquals(1_000, state.stepStartedAtMillis)
        assertEquals(Fixtures.order, state.currentStep)
    }

    @Test
    fun startTwiceDoesNothing() {
        val state = started()
        assertSame(state, Engine.reduce(state, PracticeAction.Start(9_000)))
    }

    @Test
    fun actionsBeforeStartAreIgnored() {
        val initial = Engine.newPractice(twoSteps)
        assertSame(initial, Engine.reduce(initial, PracticeAction.Submit("order", rightOrder, 5)))
        assertSame(initial, initial.hint())
    }

    @Test
    fun rightAnswerRecordsTheStepAndMovesOn() {
        val state = started(at = 1_000).submit(rightOrder, at = 4_000)
        assertEquals(1, state.stepIndex)
        assertEquals(Verdict.Correct, state.lastVerdict)
        assertEquals(
            listOf(StepResult("order", errors = 0, hintsUsed = 0, criticalError = false, millis = 3_000)),
            state.results,
        )
        assertEquals(4_000, state.stepStartedAtMillis)
        assertNull(state.lastCheck)
    }

    @Test
    fun wrongAnswerStaysOnTheStepAndSaysWhatIsWrong() {
        val state = started().submit(wrongOrder, at = 2_000)
        assertEquals(0, state.stepIndex)
        assertEquals(1, state.currentErrors)
        assertEquals(Verdict.Wrong, state.lastVerdict)
        assertEquals(setOf("a", "c"), state.lastCheck?.wrongIds)
        assertTrue(state.results.isEmpty())
    }

    @Test
    fun errorsAreCountedUntilTheRightAnswer() {
        val state =
            started()
                .submit(wrongOrder, 2_000)
                .submit(wrongOrder, 3_000)
                .submit(rightOrder, 4_000)
        assertEquals(2, state.results.single().errors)
        assertEquals(0, state.currentErrors)
    }

    @Test
    fun wrongAnswerOnACriticalStepIsCritical() {
        val onHold = started().submit(rightOrder, 2_000)
        val state = onHold.submit(Answer.Released(0.2f), 3_000)
        assertEquals(Verdict.CriticalWrong, state.lastVerdict)
        val finished = state.submit(Answer.Released(0.8f), 4_000)
        assertTrue(finished.results.last().criticalError)
    }

    @Test
    fun lastRightAnswerFinishesThePractice() {
        val state = started().submit(rightOrder, 2_000).submit(Answer.Released(0.8f), 5_000)
        assertEquals(Status.Finished, state.status)
        assertEquals(5_000, state.finishedAtMillis)
        assertEquals(2, state.results.size)
        assertNull(state.currentStep)
    }

    @Test
    fun actionsAfterFinishedAreIgnored() {
        val finished = started().submit(rightOrder, 2_000).submit(Answer.Released(0.8f), 5_000)
        assertSame(finished, Engine.reduce(finished, PracticeAction.Submit("hold", Answer.Released(0.8f), 6_000)))
        assertSame(finished, finished.hint())
    }

    @Test
    fun hintIsShownAndCountedOncePerStep() {
        val state = started().hint().hint()
        assertTrue(state.hintVisible)
        assertEquals(1, state.events.count { it is PracticeEvent.HintShown })
        val next = state.submit(rightOrder, 2_000)
        assertEquals(1, next.results.single().hintsUsed)
        assertFalse(next.hintVisible)
    }

    @Test
    fun hintOnAStepWithoutHintDoesNothing() {
        val noHint = Fixtures.procedure(listOf(Fixtures.tapZone))
        val state = Engine.reduce(Engine.newPractice(noHint), PracticeAction.Start(0))
        assertSame(state, state.hint())
    }

    @Test
    fun answerOfTheWrongTypeFails() {
        assertFailsWith<IllegalArgumentException> { started().submit(Answer.Tapped("fault"), 2_000) }
    }

    @Test
    fun duplicatedSubmitForAnOldStepIsIgnored() {
        // A double tap: the same "order" answer arrives twice, the second after the step changed.
        val afterFirst = started().submit(rightOrder, 2_000)
        val afterSecond = Engine.reduce(afterFirst, PracticeAction.Submit("order", rightOrder, 2_010))
        assertSame(afterFirst, afterSecond)
    }

    @Test
    fun examModeHasNoHints() {
        val state = started(mode = Mode.Exam)
        assertSame(state, state.hint())
    }

    @Test
    fun examModeMovesOnAfterAWrongAnswer() {
        val state = started(mode = Mode.Exam).submit(wrongOrder, 2_000)
        assertEquals(1, state.stepIndex)
        val result = state.results.single()
        assertFalse(result.passed)
        assertEquals(1, result.errors)
        assertEquals(setOf("a", "c"), state.lastCheck?.wrongIds)
    }

    @Test
    fun examModeCriticalMistakeIsRecorded() {
        val state = started(mode = Mode.Exam).submit(rightOrder, 2_000).submit(Answer.Released(0.1f), 3_000)
        assertEquals(Status.Finished, state.status)
        assertTrue(state.results.last().criticalError)
    }

    @Test
    fun theWholeSampleCanBeCompleted() {
        val state = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure()))
        assertEquals(Status.Finished, state.status)
        assertEquals(Fixtures.allSteps.map { it.id }, state.results.map { it.stepId })
    }

    @Test
    fun eventsTellTheWholeStory() {
        val state =
            started(
                at = 0,
            ).hint(10).submit(wrongOrder, 20).submit(rightOrder, 30).submit(Answer.Released(0.8f), 40)
        assertEquals(
            listOf(
                PracticeEvent.Started("sample", Mode.Practice, 0),
                PracticeEvent.HintShown("order", 10),
                PracticeEvent.Answered("order", Verdict.Wrong, listOf("a", "c"), 20),
                PracticeEvent.Answered("order", Verdict.Correct, emptyList(), 30),
                PracticeEvent.StepDone("order", passed = true, atMillis = 30),
                PracticeEvent.Answered("hold", Verdict.Correct, emptyList(), 40),
                PracticeEvent.StepDone("hold", passed = true, atMillis = 40),
                PracticeEvent.Finished(40),
            ),
            state.events,
        )
    }
}
