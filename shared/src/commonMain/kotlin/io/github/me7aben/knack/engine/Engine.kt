package io.github.me7aben.knack.engine

import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import kotlinx.serialization.Serializable

/** How a practice is run. */
@Serializable
enum class Mode {
    /** Learning: hints allowed, retry until right. */
    Practice,

    /** Evaluation: no hints, one answer per step, then the next step. */
    Exam,
}

/** Where a practice is. */
enum class Status {
    /** Created, waiting for [PracticeAction.Start]. */
    NotStarted,
    InProgress,
    Finished,
}

/** The verdict of an answer, so the UI and the feedback layer can react to it. */
@Serializable
enum class Verdict {
    Correct,
    Wrong,

    /** Wrong answer on a critical step. */
    CriticalWrong,
}

/** How one finished step went. */
data class StepResult(
    val stepId: String,
    /** Wrong answers on this step. */
    val errors: Int,
    /** 1 if the hint was shown on this step, else 0. */
    val hintsUsed: Int,
    /** True if any wrong answer happened on a critical step. */
    val criticalError: Boolean,
    val millis: Long,
    /** False only in exam mode, when the single answer was wrong. */
    val passed: Boolean = true,
)

/** Everything the engine knows about a practice. Immutable: [Engine.reduce] returns a new one. */
data class PracticeState(
    val procedure: Procedure,
    val mode: Mode = Mode.Practice,
    val status: Status = Status.NotStarted,
    val stepIndex: Int = 0,
    val results: List<StepResult> = emptyList(),
    /** Wrong answers on the current step. */
    val currentErrors: Int = 0,
    val hintVisible: Boolean = false,
    val startedAtMillis: Long? = null,
    val stepStartedAtMillis: Long? = null,
    val finishedAtMillis: Long? = null,
    /** The last check, so the UI can mark wrong elements. Cleared when the learner moves on. */
    val lastCheck: Check? = null,
    val lastVerdict: Verdict? = null,
    val events: List<PracticeEvent> = emptyList(),
) {
    /** The step being practiced, or null when not in progress. */
    val currentStep: Step?
        get() = if (status == Status.InProgress) procedure.steps.getOrNull(stepIndex) else null
}

/** Something that happens in a practice. Time comes in from outside so the engine stays pure. */
sealed interface PracticeAction {
    data class Start(
        val nowMillis: Long,
    ) : PracticeAction

    /**
     * An answer for the step [stepId]. Carrying the step id makes duplicated input harmless: a double
     * tap that arrives after the step changed is ignored instead of being judged against the next step.
     */
    data class Submit(
        val stepId: String,
        val answer: Answer,
        val nowMillis: Long,
    ) : PracticeAction

    data class ShowHint(
        val nowMillis: Long,
    ) : PracticeAction
}

/**
 * The practice state machine: `reduce(state, action) → state`. Pure, no UI and no clock.
 *
 * Rules (see EngineTest):
 * - Start: NotStarted → InProgress at step 0; sets startedAtMillis and stepStartedAtMillis.
 * - Any action before Start (except Start) or after Finished leaves the state unchanged. So does a
 *   Submit for a step that is not the current one.
 * - Submit right: adds a StepResult (errors, hint, critical flag, millis on the step), goes to the next
 *   step and resets currentErrors, hintVisible and lastCheck; after the last step, Finished with
 *   finishedAtMillis. lastVerdict = Correct.
 * - Submit wrong, practice mode: stays on the step, currentErrors + 1, lastVerdict = Wrong (CriticalWrong
 *   on a critical step). The learner can retry.
 * - Submit wrong, exam mode: the step is recorded as not passed and the practice moves on.
 * - ShowHint: practice mode only; hintVisible = true if the step has a hint; counted once per step.
 * - An answer of the wrong type for the step is a programming error: IllegalArgumentException.
 * - Every change appends a [PracticeEvent], so the same answers always give the same [Trace].
 */
object Engine {
    /** A fresh practice of [procedure] in [mode]. */
    fun newPractice(
        procedure: Procedure,
        mode: Mode = Mode.Practice,
    ): PracticeState = PracticeState(procedure, mode)

    fun reduce(
        state: PracticeState,
        action: PracticeAction,
    ): PracticeState =
        when (action) {
            is PracticeAction.Start -> start(state, action)
            is PracticeAction.Submit -> submit(state, action)
            is PracticeAction.ShowHint -> showHint(state, action)
        }

    /** Is [answer] right for [step]? Throws IllegalArgumentException if the answer type does not match. */
    fun isCorrect(
        step: Step,
        answer: Answer,
    ): Boolean = Checker.check(step, answer).correct

    private fun start(
        state: PracticeState,
        action: PracticeAction.Start,
    ): PracticeState {
        if (state.status != Status.NotStarted) return state
        return state.copy(
            status = Status.InProgress,
            startedAtMillis = action.nowMillis,
            stepStartedAtMillis = action.nowMillis,
            events = state.events + PracticeEvent.Started(state.procedure.id, state.mode, action.nowMillis),
        )
    }

    private fun showHint(
        state: PracticeState,
        action: PracticeAction.ShowHint,
    ): PracticeState {
        val step = state.currentStep
        if (step == null || !canShowHint(state, step)) return state
        return state.copy(
            hintVisible = true,
            events = state.events + PracticeEvent.HintShown(step.id, action.nowMillis),
        )
    }

    private fun canShowHint(
        state: PracticeState,
        step: Step,
    ): Boolean = state.mode == Mode.Practice && step.hint != null && !state.hintVisible

    private fun submit(
        state: PracticeState,
        action: PracticeAction.Submit,
    ): PracticeState {
        val step = state.currentStep
        if (step == null || action.stepId != step.id) return state
        val check = Checker.check(step, action.answer)
        val verdict =
            when {
                check.correct -> Verdict.Correct
                step.critical -> Verdict.CriticalWrong
                else -> Verdict.Wrong
            }
        val errors = if (check.correct) state.currentErrors else state.currentErrors + 1
        val answered =
            state.copy(
                currentErrors = errors,
                lastCheck = check,
                lastVerdict = verdict,
                events =
                    state.events + PracticeEvent.Answered(step.id, verdict, check.wrongIds.sorted(), action.nowMillis),
            )
        return when {
            check.correct -> completeStep(answered, step, passed = true, action.nowMillis)
            state.mode == Mode.Exam -> completeStep(answered, step, passed = false, action.nowMillis)
            else -> answered
        }
    }

    /** Records the current step and moves to the next one, or finishes. */
    private fun completeStep(
        state: PracticeState,
        step: Step,
        passed: Boolean,
        nowMillis: Long,
    ): PracticeState {
        val result =
            StepResult(
                stepId = step.id,
                errors = state.currentErrors,
                hintsUsed = if (state.hintVisible) 1 else 0,
                criticalError = step.critical && state.currentErrors > 0,
                millis = nowMillis - (state.stepStartedAtMillis ?: nowMillis),
                passed = passed,
            )
        val isLast = state.stepIndex == state.procedure.steps.lastIndex
        val done = state.events + PracticeEvent.StepDone(step.id, passed, nowMillis)
        return state.copy(
            status = if (isLast) Status.Finished else Status.InProgress,
            stepIndex = state.stepIndex + 1,
            results = state.results + result,
            currentErrors = 0,
            hintVisible = false,
            stepStartedAtMillis = nowMillis,
            finishedAtMillis = if (isLast) nowMillis else null,
            // In exam mode the wrong answer stays visible on the result; in practice it was right anyway.
            lastCheck = if (passed) null else state.lastCheck,
            events = if (isLast) done + PracticeEvent.Finished(nowMillis) else done,
        )
    }
}
