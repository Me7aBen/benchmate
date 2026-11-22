package io.github.me7aben.knack.scoring

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Status
import io.github.me7aben.knack.engine.StepResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoringTest {
    private fun result(
        errors: Int = 0,
        hints: Int = 0,
        critical: Boolean = false,
    ) = StepResult("s", errors, hints, critical, millis = 1_000)

    /** A finished practice with one step per result and a 60 s time target. */
    private fun finished(
        vararg results: StepResult,
        seconds: Long = 30,
    ) = PracticeState(
        procedure =
            Fixtures.procedure(
                steps = results.indices.map { Fixtures.checklist.copy(id = "s$it") },
                timeTargetSeconds = 60,
            ),
        status = Status.Finished,
        stepIndex = results.size,
        results = results.toList(),
        startedAtMillis = 0,
        finishedAtMillis = seconds * 1_000,
    )

    @Test
    fun perfectStepIsWorthFullPoints() {
        assertEquals(100, Scoring.stepPoints(result()))
    }

    @Test
    fun errorsAndHintsCostPoints() {
        assertEquals(75, Scoring.stepPoints(result(errors = 1)))
        assertEquals(80, Scoring.stepPoints(result(hints = 1)))
        assertEquals(30, Scoring.stepPoints(result(errors = 2, hints = 1)))
    }

    @Test
    fun stepPointsNeverGoBelowZero() {
        assertEquals(0, Scoring.stepPoints(result(errors = 10, hints = 1)))
    }

    @Test
    fun criticalErrorMakesTheStepWorthZero() {
        assertEquals(0, Scoring.stepPoints(result(critical = true)))
    }

    @Test
    fun perfectPracticePasses() {
        val score = Scoring.score(finished(result(), result()))
        assertEquals(200, score.points)
        assertEquals(200, score.maxPoints)
        assertEquals(100, score.percent)
        assertTrue(score.passed)
        assertEquals(0, score.criticalErrors)
        assertFalse(score.overTime)
    }

    @Test
    fun passMarkIsSeventyPercent() {
        // 100 + 55 + 55 = 210 of 300 → exactly 70 %.
        val score = Scoring.score(finished(result(), result(errors = 1, hints = 1), result(errors = 1, hints = 1)))
        assertEquals(210, score.points)
        assertTrue(score.passed)
    }

    @Test
    fun belowThePassMarkFails() {
        // 100 + 25 = 125 of 200 → 62 %.
        val score = Scoring.score(finished(result(), result(errors = 3)))
        assertEquals(125, score.points)
        assertFalse(score.passed)
    }

    @Test
    fun anyCriticalErrorFailsEvenWithHighPoints() {
        // 300 of 400 → 75 %, but one step had a critical error.
        val score = Scoring.score(finished(result(), result(), result(), result(critical = true)))
        assertEquals(1, score.criticalErrors)
        assertFalse(score.passed)
    }

    @Test
    fun goingOverTheTimeTargetCostsTenPercent() {
        val score = Scoring.score(finished(result(), result(errors = 1), seconds = 90))
        assertTrue(score.overTime)
        assertEquals(157, score.points) // 175 - 10 % = 157.5, rounded down
    }

    @Test
    fun unfinishedPracticeDoesNotPass() {
        val state =
            finished(
                result(),
                result(),
            ).copy(status = Status.InProgress, stepIndex = 1, finishedAtMillis = null)
        assertFalse(Scoring.score(state).passed)
    }

    @Test
    fun percentIsRoundedHalfUp() {
        assertEquals(70, Scoring.percent(139, 200)) // 69.5
        assertEquals(69, Scoring.percent(138, 200))
        assertEquals(0, Scoring.percent(0, 0))
    }

    @Test
    fun everyDeductionIsListed() {
        val step = Scoring.stepScore(result(errors = 2, hints = 1))
        assertEquals(listOf(Deduction.WrongAnswer, Deduction.WrongAnswer, Deduction.HintUsed), step.deductions)
        assertEquals(listOf(Deduction.CriticalError), Scoring.stepScore(result(critical = true)).deductions)
    }

    @Test
    fun scoreExplainsEveryStep() {
        val score = Scoring.score(finished(result(), result(errors = 1)))
        assertEquals(listOf(100, 75), score.steps.map { it.points })
    }

    @Test
    fun stepNotPassedInExamModeIsWorthZero() {
        val step = StepResult("s", errors = 1, hintsUsed = 0, criticalError = false, millis = 1_000, passed = false)
        assertEquals(0, Scoring.stepPoints(step))
        assertEquals(listOf(Deduction.WrongAnswer, Deduction.NotPassed), Scoring.stepScore(step).deductions)
    }
}
