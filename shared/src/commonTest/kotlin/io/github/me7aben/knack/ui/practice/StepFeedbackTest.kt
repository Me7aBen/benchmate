package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.Trace
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.ui.kit.loadRj45
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pause after each answer: screen state only, never a change to the engine or its trace. */
class StepFeedbackTest {
    private var now = 0L

    private fun session(
        procedure: Procedure,
        mode: Mode,
    ) = PracticeSession(procedure, mode, clock = {
        now += 1_000
        now
    })

    @Test
    fun aRightAnswerKeepsTheAnsweredStepOnScreenUntilContinue() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            session.answerRight()
            assertIs<StepFeedback.Correct>(session.stepFeedback)
            assertEquals("gather", session.displayedStep?.id, "the answered step stays, frozen")
            assertEquals("strip-jacket", session.step?.id, "the engine already moved on")
            session.continueAfterFeedback()
            assertNull(session.stepFeedback)
            assertEquals("strip-jacket", session.displayedStep?.id)
        }

    @Test
    fun aMistakeAsksForARetryOnTheSameStep() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            session.answer(Answer.Checked(setOf("cable")))
            assertIs<StepFeedback.Mistake>(session.stepFeedback)
            session.continueAfterFeedback()
            assertEquals("gather", session.displayedStep?.id, "Retry keeps the learner on the step")
            assertTrue(session.showingMistake, "the marks stay until the learner changes the answer")
        }

    @Test
    fun aCriticalMistakeGetsItsOwnPanelAndRetryLiftsThePause() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            repeat(5) {
                session.answerRight()
                session.continueAfterFeedback()
            }
            session.answer(Answer.Released(0.4f))
            assertIs<StepFeedback.Critical>(session.stepFeedback)
            session.continueAfterFeedback()
            assertFalse(session.criticalPause)
        }

    @Test
    fun anExamNeverSaysRightOrWrong() =
        runTest {
            val session = session(loadRj45(), Mode.Exam)
            session.answer(Answer.Checked(emptySet()))
            assertIs<StepFeedback.Saved>(session.stepFeedback, "a wrong answer is only saved")
            session.continueAfterFeedback()
            session.answerRight()
            assertIs<StepFeedback.Saved>(session.stepFeedback, "a right one too")
        }

    @Test
    fun theStreakCountsRightAnswersInARowAndAMistakeResetsIt() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            repeat(3) {
                session.answerRight()
                session.continueAfterFeedback()
            }
            assertEquals(STREAK_FOR_COMBO, session.streak)
            session.answer(Answer.Value(0.0))
            assertEquals(0, session.streak)
        }

    @Test
    fun theLastPanelLeadsToKitComplete() =
        runTest {
            val session = session(loadRj45(), Mode.Practice)
            while (!session.finished) {
                session.answerRight()
                if (!session.finished) session.continueAfterFeedback()
            }
            assertFalse(session.completed, "the last panel shows first")
            assertEquals("verify", session.displayedStep?.id)
            session.continueAfterFeedback()
            assertTrue(session.completed)
            assertEquals("verify", session.displayedStep?.id, "the last step stays behind the kit-complete moment")
        }

    @Test
    fun thePauseNeverChangesTheTrace() =
        runTest {
            val procedure = loadRj45()
            var pausedClock = 0L
            var straightClock = 0L
            val paused =
                PracticeSession(procedure, Mode.Practice, clock = {
                    pausedClock += 1_000
                    pausedClock
                })
            val straight =
                PracticeSession(procedure, Mode.Practice, clock = {
                    straightClock += 1_000
                    straightClock
                })
            while (!paused.finished) {
                paused.answerRight()
                paused.continueAfterFeedback()
            }
            while (!straight.finished) straight.answerRight()
            assertEquals(Trace.encode(straight.state.events), Trace.encode(paused.state.events))
        }

    @Test
    fun theWellDoneLineIsPickedFromTheStepIndex() {
        assertEquals(listOf(0, 1, 2, 3, 0), (0..4).map(::correctLineIndex))
    }
}
