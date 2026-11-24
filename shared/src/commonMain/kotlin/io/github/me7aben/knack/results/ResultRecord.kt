package io.github.me7aben.knack.results

import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeEvent
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Status
import io.github.me7aben.knack.engine.Trace
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.Scoring
import kotlinx.serialization.Serializable

/**
 * One attempt, ready to leave Knack: what an LMS gradebook or an xAPI store needs and nothing more.
 *
 * Privacy: the learner is only the display name they joined with. No email, no account id. The teacher
 * maps names to the LMS roster when importing (see [GradebookCsv]).
 */
@Serializable
data class ResultRecord(
    /** The display name the learner chose. */
    val learner: String,
    val procedureId: String,
    val procedureTitle: LocalizedText,
    val mode: Mode,
    /** False when the attempt was exported before the last step. Such an attempt never passes. */
    val completed: Boolean,
    val points: Int,
    val maxPoints: Int,
    /** 0–100, rounded half up, as in [Score.percent]. */
    val percent: Int,
    val passed: Boolean,
    val criticalErrors: Int,
    val overTime: Boolean,
    /** The scale the teacher chose, and [percent] written in it ("17/20", "B", "85%"). */
    val scale: GradeScale,
    val grade: String,
    val steps: List<StepRecord>,
    /** Epoch milliseconds, or null if the practice never started. */
    val startedAtMillis: Long?,
    /** Epoch milliseconds, or null if the practice did not finish. */
    val finishedAtMillis: Long?,
    /** [traceHash] of the attempt's [Trace]: the same answers give the same hash on every platform. */
    val traceHash: String,
) {
    companion object {
        /**
         * The record of [state], scored with [score] (by default the engine's [Scoring.score]), for
         * [learner], with the grade written in [scale].
         */
        fun from(
            state: PracticeState,
            learner: String,
            scale: GradeScale,
            score: Score = Scoring.score(state),
        ): ResultRecord {
            val scores = score.steps.associateBy { it.stepId }
            return ResultRecord(
                learner = learner,
                procedureId = state.procedure.id,
                procedureTitle = state.procedure.title,
                mode = state.mode,
                completed = state.status == Status.Finished,
                points = score.points,
                maxPoints = score.maxPoints,
                percent = score.percent,
                passed = score.passed,
                criticalErrors = score.criticalErrors,
                overTime = score.overTime,
                scale = scale,
                grade = scale.format(score.percent),
                steps =
                    state.results.map { result ->
                        val stepScore = scores[result.stepId] ?: Scoring.stepScore(result)
                        StepRecord(
                            stepId = result.stepId,
                            points = stepScore.points,
                            passed = result.passed,
                            errors = result.errors,
                            hintsUsed = result.hintsUsed,
                            criticalError = result.criticalError,
                            millis = result.millis,
                            deductions = stepScore.deductions,
                        )
                    },
                startedAtMillis = state.startedAtMillis,
                finishedAtMillis = state.finishedAtMillis,
                traceHash = traceHash(state.events),
            )
        }

        /**
         * A short fingerprint of a trace: the first 16 hexadecimal characters (64 bits) of the SHA-1 of
         * the UTF-8 bytes of [Trace.encode]. Pure Kotlin (see [Sha1]), so JVM, Android and iOS agree.
         * It identifies an attempt in exports and seeds the xAPI statement ids; it is not a signature.
         */
        fun traceHash(events: List<PracticeEvent>): String =
            Sha1.digest(Trace.encode(events).encodeToByteArray()).toHex().take(TRACE_HASH_CHARS)

        private const val TRACE_HASH_CHARS = 16
    }
}

/** How one step went, with the reasons it lost points. */
@Serializable
data class StepRecord(
    val stepId: String,
    val points: Int,
    val passed: Boolean,
    val errors: Int,
    val hintsUsed: Int,
    val criticalError: Boolean,
    val millis: Long,
    val deductions: List<Deduction>,
)
