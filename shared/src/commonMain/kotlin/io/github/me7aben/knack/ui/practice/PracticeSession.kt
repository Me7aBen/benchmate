package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Status
import io.github.me7aben.knack.engine.Verdict
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.Scoring
import io.github.me7aben.knack.ui.feedback.FeedbackSink
import io.github.me7aben.knack.ui.interaction.Mark

/**
 * One practice on screen: the engine state, the learner's draft for the current step and what the
 * last answer marked. Every action goes through [Engine.reduce]; after each one the new engine
 * events become feedback events on [feedback] (see [StepBinding.feedbackEvents]).
 *
 * Plain Compose state with no coroutines, so it works the same in a composition and in a test.
 * [clock] gives the time in milliseconds; tests pass a fake one.
 */
@Stable
class PracticeSession(
    procedure: Procedure,
    val mode: Mode,
    private val clock: () -> Long,
    private val feedback: FeedbackSink = FeedbackSink {},
) {
    var state: PracticeState by mutableStateOf(Engine.reduce(Engine.newPractice(procedure, mode), start()))
        private set

    var draft: Draft by mutableStateOf(state.currentStep?.let(StepBinding::initialDraft) ?: Draft.Gesture)
        private set

    /** True while the last wrong answer is shown; editing the draft or retrying hides it. */
    var showingMistake: Boolean by mutableStateOf(false)
        private set

    val procedure: Procedure get() = state.procedure

    /** The step on screen, or null once the practice is finished. */
    val step: Step? get() = state.currentStep

    val finished: Boolean get() = state.status == Status.Finished

    val score: Score get() = Scoring.score(state)

    /** True while a critical mistake pauses the step (practice mode); the learner must retry. */
    val criticalPause: Boolean
        get() = showingMistake && state.lastVerdict == Verdict.CriticalWrong

    val marks: Map<String, Mark>
        get() = step?.takeIf { showingMistake }?.let { StepBinding.marksFor(it, state.lastCheck) }.orEmpty()

    val mistake: Mistake?
        get() = step?.takeIf { showingMistake }?.let { StepBinding.mistakeFor(it, state.lastCheck) }

    /** The hint button is offered in practice mode, when the step has a hint that is not shown yet. */
    val canShowHint: Boolean
        get() = mode == Mode.Practice && step?.hint != null && !state.hintVisible

    /** The answer the draft would submit now, or null while it is incomplete. */
    val pendingAnswer: Answer?
        get() = step?.let { StepBinding.answerFor(it, draft) }

    private fun start() = PracticeAction.Start(clock())

    /** The learner changed the draft: it replaces the old one and hides the last mistake. */
    fun edit(newDraft: Draft) {
        draft = newDraft
        showingMistake = false
    }

    /** Dismisses the critical pause so the learner can try the step again. */
    fun retry() {
        showingMistake = false
    }

    /** Submits the draft of the step [stepId] (check button). Does nothing while it is incomplete. */
    fun submitDraft(stepId: String) {
        pendingAnswer?.let { submit(stepId, it) }
    }

    /**
     * Submits [answer] for the step [stepId], the step the control was drawn for. A second tap that
     * lands after the step changed still carries the old id, so the engine ignores it instead of
     * judging it against the next step.
     */
    fun submit(
        stepId: String,
        answer: Answer,
    ) = dispatch(PracticeAction.Submit(stepId, answer, clock()))

    fun showHint() = dispatch(PracticeAction.ShowHint(clock()))

    private fun dispatch(action: PracticeAction) {
        val before = state
        val after = Engine.reduce(before, action)
        if (after == before) return
        state = after
        val next = after.currentStep
        val moved = next?.id != before.currentStep?.id
        if (moved) {
            draft = next?.let(StepBinding::initialDraft) ?: Draft.Gesture
        }
        if (action is PracticeAction.Submit) showingMistake = !moved && after.lastCheck?.correct == false
        StepBinding.feedbackEvents(before, after).forEach(feedback::onEvent)
    }
}
