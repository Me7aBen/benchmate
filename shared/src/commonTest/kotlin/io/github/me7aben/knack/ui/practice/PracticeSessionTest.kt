package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.Critical
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.Error
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.Hint
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.PracticeComplete
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.StepComplete
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.kit.loadRj45
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Full runs of the bundled RJ45 package through the session, the way the screen drives it. */
class PracticeSessionTest {
    private val heard = mutableListOf<FeedbackEvent>()
    private var now = 0L

    private fun session(
        procedure: Procedure,
        mode: Mode,
    ) = PracticeSession(procedure, mode, clock = {
        now += 1_000
        now
    }) { heard += it }

    private fun rightAnswer(step: Step): Answer =
        when (step) {
            is Step.Order -> Answer.Ordered(step.correctOrder)
            is Step.TapZone -> Answer.Tapped(step.correctZoneIds.first())
            is Step.TapSequence -> Answer.TappedSequence(step.correctSequence)
            is Step.DragToTarget -> Answer.Placed(step.placement)
            is Step.SetValue -> Answer.Value(step.target)
            is Step.Hold -> Answer.Released((step.windowStart + step.windowEnd) / 2)
            is Step.Checklist -> Answer.Checked(step.items.mapTo(mutableSetOf()) { it.id })
        }

    /** Answers like the screen: gestures submit at once, the rest go through the draft and the check button. */
    private fun PracticeSession.answer(answer: Answer) {
        val step = step!!
        if (StepBinding.answersOnGesture(step)) {
            submit(step.id, answer)
            return
        }
        edit(
            when (answer) {
                is Answer.Ordered -> Draft.Ordered(answer.itemIds)
                is Answer.Value -> Draft.Value(answer.value)
                is Answer.Checked -> Draft.Checked(answer.itemIds)
                is Answer.Placed -> Draft.Placed(answer.pieceToTarget)
                else -> error("not a draft answer: $answer")
            },
        )
        submitDraft(step.id)
    }

    private fun PracticeSession.answerRight() = answer(rightAnswer(step!!))

    @Test
    fun practiceRunWithAHintAMistakeAndACriticalRetry() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)

            assertEquals("gather", session.step?.id)
            assertTrue(session.canShowHint)
            session.showHint()
            assertFalse(session.canShowHint, "one hint per step")
            session.answer(Answer.Checked(setOf("cable")))
            assertTrue(session.showingMistake)
            assertEquals(Mark.Wrong, session.marks["crimper"])
            assertEquals(null, session.marks["cable"], "checked items are fine")
            session.edit(Draft.Checked(setOf("cable", "plugs")))
            assertFalse(session.showingMistake, "editing hides the last mistake")
            session.answerRight()

            repeat(4) { session.answerRight() }
            assertEquals("crimp", session.step?.id)
            session.answer(Answer.Released(0.5f))
            assertTrue(session.criticalPause)
            assertEquals(mapOf("crimp" to Mark.Critical), session.marks)
            session.retry()
            assertFalse(session.criticalPause)
            session.answerRight()
            session.answerRight()

            assertTrue(session.finished)
            assertNull(session.step)
            assertEquals(
                listOf(
                    Hint,
                    StepComplete,
                    StepComplete,
                    StepComplete,
                    StepComplete,
                    StepComplete,
                    Critical,
                    StepComplete,
                    PracticeComplete,
                ),
                heard,
            )
            val score = session.score
            // gather: 100 - 25 (one wrong) - 20 (hint); crimp: 0 (critical); five clean steps: 500.
            assertEquals(555, score.points)
            assertEquals(700, score.maxPoints)
            assertEquals(79, score.percent)
            assertEquals(1, score.criticalErrors)
            assertFalse(score.passed, "a critical error fails the practice")
        }

    @Test
    fun examRunMovesOnAfterEachAnswerAndOffersNoHints() =
        runTest {
            val session = session(loadRj45(), Mode.Exam)
            repeat(3) {
                assertFalse(session.canShowHint)
                session.answerRight()
            }
            assertEquals("trim-wires", session.step?.id)
            session.answer(Answer.Value(20.0))
            assertEquals("inspect-plug", session.step?.id, "exam mode does not wait for a retry")
            assertFalse(session.showingMistake)
            session.answer(Answer.Tapped("pin1"))
            session.answerRight()
            session.answerRight()

            assertTrue(session.finished)
            assertEquals(
                listOf(StepComplete, StepComplete, StepComplete, Error, Error, StepComplete, PracticeComplete),
                heard,
            )
            val score = session.score
            assertEquals(500, score.points)
            assertEquals(71, score.percent)
            assertTrue(score.passed)
            assertEquals(2, score.steps.count { it.points == 0 })
        }

    @Test
    fun aLateSecondTapForTheLastStepIsIgnored() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            val first = session.step!!
            session.answerRight()
            val afterFirst = session.state
            heard.clear()
            session.submit(first.id, rightAnswer(first))
            assertEquals(afterFirst, session.state, "the engine drops answers for a step that is not current")
            assertEquals(emptyList(), heard)
        }

    @Test
    fun thePlugStepWaitsForEveryWireAndMarksTheSlots() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            repeat(2) { session.answerRight() }
            val step = session.step as Step.Order
            assertEquals("t568b-order", step.id)
            assertEquals(Draft.Slots(List(8) { null }), session.draft, "the plug starts with every slot empty")
            assertNull(session.pendingAnswer, "seven wires are not an answer yet")
            val swapped =
                step.correctOrder.toMutableList().apply {
                    this[2] = step.correctOrder[5]
                    this[5] =
                        step.correctOrder[2]
                }
            session.edit(Draft.Slots(swapped))
            session.submit(step.id, session.pendingAnswer!!)
            assertTrue(session.showingMistake)
            assertEquals(
                setOf(step.correctOrder[2], step.correctOrder[5]),
                session.marks.keys,
                "the two swapped wires are marked",
            )
        }
}
