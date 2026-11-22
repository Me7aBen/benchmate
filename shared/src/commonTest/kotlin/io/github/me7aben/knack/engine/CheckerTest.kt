package io.github.me7aben.knack.engine

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the checker says is wrong, beyond right or wrong (right/wrong itself is in IsCorrectTest). */
class CheckerTest {
    @Test
    fun orderMarksMisplacedItems() {
        val check = Checker.check(Fixtures.order, Answer.Ordered(listOf("a", "c", "b")))
        assertEquals(setOf("b", "c"), check.wrongIds)
    }

    @Test
    fun tapZoneMarksTheTappedZone() {
        assertEquals(setOf("ok"), Checker.check(Fixtures.tapZone, Answer.Tapped("ok")).wrongIds)
    }

    @Test
    fun sequenceMarksWrongTapsAndMissingOnes() {
        val check = Checker.check(Fixtures.tapSequence, Answer.TappedSequence(listOf("n1", "n2")))
        assertEquals(setOf("n2"), check.wrongIds) // n2 tapped too early, and n2 is also still missing
    }

    @Test
    fun placementMarksWrongAndUnplacedPieces() {
        val check = Checker.check(Fixtures.dragToTarget, Answer.Placed(mapOf("joint1" to "cold")))
        assertEquals(setOf("joint1", "joint2"), check.wrongIds)
    }

    @Test
    fun checklistMarksUncheckedItems() {
        assertEquals(setOf("y"), Checker.check(Fixtures.checklist, Answer.Checked(setOf("x"))).wrongIds)
    }

    @Test
    fun valueSaysHowFarAndWhichWay() {
        assertEquals(-60.0, Checker.check(Fixtures.setValue, Answer.Value(150.0)).delta)
        assertEquals(20.0, Checker.check(Fixtures.setValue, Answer.Value(250.0)).delta)
        assertEquals(0.0, Checker.check(Fixtures.setValue, Answer.Value(225.0)).delta)
    }

    @Test
    fun holdSaysEarlyOrLate() {
        assertTrue(Checker.check(Fixtures.hold, Answer.Released(0.5f)).delta!! < 0)
        assertTrue(Checker.check(Fixtures.hold, Answer.Released(1.0f)).delta!! > 0)
    }

    @Test
    fun rightAnswersHaveNothingWrong() {
        Fixtures.allSteps.zip(Fixtures.rightAnswers).forEach { (step, answer) ->
            val check = Checker.check(step, answer)
            assertTrue(check.correct, step.id)
            assertTrue(check.wrongIds.isEmpty(), step.id)
        }
    }
}
