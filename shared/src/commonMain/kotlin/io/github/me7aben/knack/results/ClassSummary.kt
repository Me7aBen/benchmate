package io.github.me7aben.knack.results

import io.github.me7aben.knack.model.Procedure

/** One learner's attempt in a [ClassSummary]. Step positions are 0-based indexes in the procedure. */
data class LearnerLine(
    val learner: String,
    val errors: Int,
    /** The first step where this learner went wrong, or null after a clean attempt. */
    val firstMistakeStep: Int?,
    val hints: Int,
    val percent: Int,
    val passed: Boolean,
    /** The first step with a critical error, or null. A critical error leaves the attempt without a grade. */
    val criticalStep: Int?,
)

/** A step where [learners] learners went wrong at least once. */
data class StepMistakes(
    val stepIndex: Int,
    val stepId: String,
    val learners: Int,
)

/**
 * A live class at the end, for one procedure: one line per learner (their latest attempt), the class
 * at a glance and the steps where most of them went wrong. Pure; the screen words and formats it.
 *
 * @property lines graded attempts from the highest percent down (ties by name), then the critical ones.
 * @property averagePercent mean percent of the graded attempts, rounded half up; null when none is graded.
 * @property mistakes steps with at least one learner wrong, most learners first (ties by step order).
 */
data class ClassSummary(
    val lines: List<LearnerLine>,
    val averagePercent: Int?,
    val passed: Int,
    val criticals: Int,
    val mistakes: List<StepMistakes>,
) {
    val learners: Int get() = lines.size

    companion object {
        /** The summary of [records] that belong to [procedure]; the others are ignored. */
        fun of(
            records: List<ResultRecord>,
            procedure: Procedure,
        ): ClassSummary {
            val stepIndex = procedure.steps.withIndex().associate { (index, step) -> step.id to index }
            val latest =
                records
                    .filter { it.procedureId == procedure.id }
                    .groupBy { it.learner }
                    .values
                    .map { own -> own.maxBy { it.finishedAtMillis ?: it.startedAtMillis ?: 0L } }
            val lines = latest.map { line(it, stepIndex) }
            val graded = lines.filter { it.criticalStep == null }
            return ClassSummary(
                lines =
                    graded.sortedWith(compareByDescending<LearnerLine> { it.percent }.thenBy { it.learner }) +
                        (lines - graded.toSet()).sortedBy { it.learner },
                averagePercent =
                    graded.takeIf { it.isNotEmpty() }?.let { list ->
                        (list.sumOf { it.percent } * 2 + list.size) / (list.size * 2)
                    },
                passed = lines.count { it.passed },
                criticals = lines.size - graded.size,
                mistakes = mistakes(latest, stepIndex),
            )
        }

        private fun line(
            record: ResultRecord,
            stepIndex: Map<String, Int>,
        ): LearnerLine {
            fun firstIndex(where: (StepRecord) -> Boolean): Int? =
                record.steps
                    .filter(where)
                    .mapNotNull { stepIndex[it.stepId] }
                    .minOrNull()
            return LearnerLine(
                learner = record.learner,
                errors = record.steps.sumOf { it.errors },
                firstMistakeStep = firstIndex(::wentWrong),
                hints = record.steps.sumOf { it.hintsUsed },
                percent = record.percent,
                passed = record.passed,
                criticalStep = if (record.criticalErrors > 0) firstIndex { it.criticalError } ?: 0 else null,
            )
        }

        private fun mistakes(
            records: List<ResultRecord>,
            stepIndex: Map<String, Int>,
        ): List<StepMistakes> =
            records
                .flatMap { record ->
                    record.steps
                        .filter(::wentWrong)
                        .map { it.stepId }
                        .distinct()
                }.groupingBy { it }
                .eachCount()
                .mapNotNull { (stepId, count) -> stepIndex[stepId]?.let { StepMistakes(it, stepId, count) } }
                .sortedWith(compareByDescending<StepMistakes> { it.learners }.thenBy { it.stepIndex })

        private fun wentWrong(step: StepRecord): Boolean = step.errors > 0 || !step.passed || step.criticalError
    }
}
