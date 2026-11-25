package io.github.me7aben.knack.results

import io.github.me7aben.knack.results.ResultsFixtures.T0
import io.github.me7aben.knack.results.ResultsFixtures.procedure
import io.github.me7aben.knack.scoring.GradeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClassSummaryTest {
    private fun clean(learner: String) = ResultRecord.from(ResultsFixtures.clean(), learner, GradeScale.Twenty)

    private fun mistake(
        learner: String,
        start: Long = T0,
    ) = ResultRecord.from(ResultsFixtures.hintAndMistake(start), learner, GradeScale.Twenty)

    private fun critical(learner: String): ResultRecord {
        val record = clean(learner)
        return record.copy(
            criticalErrors = 1,
            passed = false,
            steps = record.steps.map { if (it.stepId == "tap") it.copy(errors = 1, criticalError = true) else it },
        )
    }

    @Test
    fun linesGoFromTheBestGradeDownWithCriticalAttemptsLast() {
        val summary = ClassSummary.of(listOf(critical("Diego"), mistake("Lucía"), clean("Sofía")), procedure)

        assertEquals(listOf("Sofía", "Lucía", "Diego"), summary.lines.map { it.learner })
        val lucia = summary.lines[1]
        assertEquals(1, lucia.errors)
        assertEquals(0, lucia.firstMistakeStep)
        assertEquals(1, lucia.hints)
        assertNull(lucia.criticalStep)
        assertEquals(1, summary.lines[2].criticalStep, "the tap step is the second one")
    }

    @Test
    fun theGlanceCountsOnlyGradedAttemptsInTheAverage() {
        val sofia = clean("Sofía")
        val lucia = mistake("Lucía")
        val summary = ClassSummary.of(listOf(sofia, lucia, critical("Diego")), procedure)

        val expected = (sofia.percent * 2 + lucia.percent * 2 + 2) / 4
        assertEquals(expected, summary.averagePercent)
        assertEquals(1, summary.criticals)
        assertEquals(3, summary.learners)
        assertEquals(listOf(sofia, lucia).count { it.passed }, summary.passed)
    }

    @Test
    fun theStepMostLearnersMissedComesFirst() {
        val summary =
            ClassSummary.of(listOf(mistake("Ana"), mistake("Lucía"), critical("Diego"), clean("Sofía")), procedure)

        assertEquals(listOf(StepMistakes(0, "order", 2), StepMistakes(1, "tap", 1)), summary.mistakes)
    }

    @Test
    fun onlyTheLatestAttemptOfEachLearnerCounts() {
        val first = mistake("Ana", start = T0)
        val second = clean("Ana").copy(startedAtMillis = T0 + 60_000, finishedAtMillis = T0 + 70_000)

        val summary = ClassSummary.of(listOf(second, first), procedure)

        assertEquals(1, summary.learners)
        assertEquals(0, summary.lines.single().errors)
        assertEquals(emptyList(), summary.mistakes)
    }

    @Test
    fun recordsOfAnotherProcedureAreLeftOut() {
        val other = clean("Ana").copy(procedureId = "breadboard-led")

        val summary = ClassSummary.of(listOf(other), procedure)

        assertEquals(0, summary.learners)
        assertNull(summary.averagePercent)
    }
}
