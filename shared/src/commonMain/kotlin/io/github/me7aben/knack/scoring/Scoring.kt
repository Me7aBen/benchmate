package io.github.me7aben.knack.scoring

import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Status
import io.github.me7aben.knack.engine.StepResult

/** Why a step lost points. The result screen lists these, so a grade is never a mystery. */
enum class Deduction {
    WrongAnswer,
    HintUsed,
    CriticalError,
    NotPassed,
}

/** The points of one step and what was taken away. */
data class StepScore(
    val stepId: String,
    val points: Int,
    val deductions: List<Deduction>,
)

/** The outcome of a practice. */
data class Score(
    val points: Int,
    val maxPoints: Int,
    val passed: Boolean,
    val criticalErrors: Int,
    val overTime: Boolean,
    /** Points as a whole percentage of the maximum (0–100, rounded half up). Shown with a [GradeScale]. */
    val percent: Int = 0,
    val steps: List<StepScore> = emptyList(),
)

/**
 * Scoring rules. Pure functions. The numbers are a first proposal: change them here and in ScoringTest.
 *
 * - Each step is worth [POINTS_PER_STEP], minus [ERROR_PENALTY] per wrong answer and [HINT_PENALTY] if
 *   the hint was used, never below 0. A step with a critical error, or not passed in exam mode, is worth 0.
 * - Over the procedure's time target: total minus [OVERTIME_PENALTY_PERCENT] % (rounded down).
 * - Passed: practice finished, no critical errors, and points >= [PASS_PERCENT] % of the maximum.
 * - percent: points as 0–100, rounded half up. How it is shown (percent, 0–20, letters) is a [GradeScale].
 */
object Scoring {
    const val POINTS_PER_STEP = 100
    const val ERROR_PENALTY = 25
    const val HINT_PENALTY = 20
    const val OVERTIME_PENALTY_PERCENT = 10
    const val PASS_PERCENT = 70

    fun stepPoints(result: StepResult): Int = stepScore(result).points

    fun stepScore(result: StepResult): StepScore {
        val deductions =
            buildList {
                repeat(result.errors) { add(Deduction.WrongAnswer) }
                repeat(result.hintsUsed) { add(Deduction.HintUsed) }
                if (result.criticalError) add(Deduction.CriticalError)
                if (!result.passed) add(Deduction.NotPassed)
            }
        val points =
            if (result.criticalError || !result.passed) {
                0
            } else {
                (POINTS_PER_STEP - ERROR_PENALTY * result.errors - HINT_PENALTY * result.hintsUsed).coerceAtLeast(0)
            }
        return StepScore(result.stepId, points, deductions)
    }

    fun score(state: PracticeState): Score {
        val steps = state.results.map(::stepScore)
        val maxPoints = state.procedure.steps.size * POINTS_PER_STEP
        val overTime = isOverTime(state)
        val raw = steps.sumOf { it.points }
        val points = if (overTime) raw * (FULL_PERCENT - OVERTIME_PENALTY_PERCENT) / FULL_PERCENT else raw
        val criticalErrors = state.results.count { it.criticalError }
        val passed =
            state.status == Status.Finished &&
                criticalErrors == 0 &&
                points * FULL_PERCENT >= maxPoints * PASS_PERCENT
        return Score(
            points = points,
            maxPoints = maxPoints,
            passed = passed,
            criticalErrors = criticalErrors,
            overTime = overTime,
            percent = percent(points, maxPoints),
            steps = steps,
        )
    }

    /** [points] of [maxPoints] as 0–100, rounded half up (69.5 → 70). */
    fun percent(
        points: Int,
        maxPoints: Int,
    ): Int = if (maxPoints <= 0) 0 else (2 * points * FULL_PERCENT + maxPoints) / (2 * maxPoints)

    private fun isOverTime(state: PracticeState): Boolean {
        val target = state.procedure.timeTargetSeconds
        val start = state.startedAtMillis
        val end = state.finishedAtMillis
        return target != null && start != null && end != null && end - start > target * MILLIS_PER_SECOND
    }

    private const val MILLIS_PER_SECOND = 1_000L
    private const val FULL_PERCENT = 100
}
