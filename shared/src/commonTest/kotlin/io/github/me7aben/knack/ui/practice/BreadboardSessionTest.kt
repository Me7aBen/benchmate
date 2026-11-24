package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.Critical
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.Error
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.PracticeComplete
import io.github.me7aben.knack.ui.feedback.FeedbackEvent.StepComplete
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.kit.loadBreadboard
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Full runs of the bundled breadboard package, the way the screen drives it. */
class BreadboardSessionTest {
    private val heard = mutableListOf<FeedbackEvent>()
    private var now = 0L

    private fun session(
        procedure: Procedure,
        mode: Mode,
    ) = PracticeSession(procedure, mode, clock = {
        now += 1_000
        now
    }) { heard += it }

    private val shorted =
        Answer.Placed(
            mapOf(
                "jumper-red" to "plus-minus",
                "resistor" to "9-12",
                "led" to "12-13",
                "jumper-black" to "13-minus",
            ),
        )

    @Test
    fun aPracticeRunCatchesTheShortCircuitAndPassesAfterTheFix() =
        runTest {
            val session = session(loadBreadboard(), Mode.Practice)
            repeat(3) { session.answerRight() }
            assertEquals("build", session.step?.id)
            session.answer(shorted)
            assertTrue(session.criticalPause, "joining the rails is a critical mistake")
            assertEquals(Mark.Critical, session.marks["jumper-red"])
            session.retry()
            session.answerRight()
            repeat(3) { session.answerRight() }

            assertTrue(session.finished)
            assertEquals(
                listOf(
                    StepComplete,
                    StepComplete,
                    StepComplete,
                    Critical,
                    StepComplete,
                    StepComplete,
                    StepComplete,
                    PracticeComplete,
                ),
                heard,
            )
            val score = session.score
            assertEquals(1, score.criticalErrors)
            assertFalse(score.passed, "a short circuit fails the practice")
        }

    @Test
    fun aCleanExamRunPassesWithFullMarks() =
        runTest {
            val session = session(loadBreadboard(), Mode.Exam)
            while (!session.finished) {
                assertFalse(session.canShowHint, "no hints in an exam")
                session.answerRight()
            }
            val score = session.score
            assertEquals(score.maxPoints, score.points)
            assertEquals(100, score.percent)
            assertTrue(score.passed)
            assertEquals(PracticeComplete, heard.last())
        }

    @Test
    fun anExamWithAWrongResistorLosesThatStepOnly() =
        runTest {
            val session = session(loadBreadboard(), Mode.Exam)
            repeat(2) { session.answerRight() }
            assertEquals("resistor-value", session.step?.id)
            session.answer(Answer.Value(100.0))
            assertEquals("build", session.step?.id, "the exam moves on")
            while (!session.finished) session.answerRight()
            assertEquals(Error, heard[2])
            assertEquals(600, session.score.points)
            assertTrue(session.score.passed)
        }

    @Test
    fun practiceShowsTheRightRowsAfterAMistakeAndAnExamNever() =
        runTest {
            val practice = session(loadBreadboard(), Mode.Practice)
            repeat(3) { practice.answerRight() }
            val build = practice.step as Step.DragToTarget
            assertEquals(emptyList(), pulseSpans(practice, build, emptyMap()), "nothing pulses before a mistake")
            practice.answer(shorted)
            practice.retry()
            assertEquals(
                listOf("plus-9"),
                pulseSpans(practice, build, shorted.pieceToTarget),
                "the red jumper's row pulses after the retry",
            )
            val fixed = shorted.pieceToTarget + ("jumper-red" to "plus-9")
            assertEquals(emptyList(), pulseSpans(practice, build, fixed), "it stops once the part is there")

            val exam = session(loadBreadboard(), Mode.Exam)
            repeat(3) { exam.answerRight() }
            assertEquals(emptyList(), pulseSpans(exam, exam.step as Step.DragToTarget, emptyMap()))
        }

    @Test
    fun theGuidedOrderFollowsThePackage() =
        runTest {
            val build = loadBreadboard().steps.first { it.id == "build" } as Step.DragToTarget
            assertEquals("jumper-red", nextPiece(build, emptyMap()))
            assertEquals("led", nextPiece(build, mapOf("jumper-red" to "plus-9", "resistor" to "9-12")))
            assertEquals(
                "resistor",
                nextPiece(build, mapOf("jumper-red" to "plus-9", "led" to "12-13")),
                "free order still works",
            )
            assertEquals(null, nextPiece(build, build.placement))
        }
}
