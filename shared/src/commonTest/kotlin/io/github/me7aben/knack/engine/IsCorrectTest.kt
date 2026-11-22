package io.github.me7aben.knack.engine

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsCorrectTest {
    @Test
    fun order() {
        assertTrue(Engine.isCorrect(Fixtures.order, Answer.Ordered(listOf("a", "b", "c"))))
        assertFalse(Engine.isCorrect(Fixtures.order, Answer.Ordered(listOf("b", "a", "c"))))
    }

    @Test
    fun tapZone() {
        assertTrue(Engine.isCorrect(Fixtures.tapZone, Answer.Tapped("fault")))
        assertFalse(Engine.isCorrect(Fixtures.tapZone, Answer.Tapped("ok")))
    }

    @Test
    fun tapSequence() {
        assertTrue(Engine.isCorrect(Fixtures.tapSequence, Answer.TappedSequence(listOf("n1", "n3", "n2"))))
        assertFalse(Engine.isCorrect(Fixtures.tapSequence, Answer.TappedSequence(listOf("n1", "n2", "n3"))))
        assertFalse(Engine.isCorrect(Fixtures.tapSequence, Answer.TappedSequence(listOf("n1", "n3"))))
    }

    @Test
    fun dragToTarget() {
        val right = mapOf("joint1" to "good", "joint2" to "cold")
        assertTrue(Engine.isCorrect(Fixtures.dragToTarget, Answer.Placed(right)))
        assertFalse(Engine.isCorrect(Fixtures.dragToTarget, Answer.Placed(mapOf("joint1" to "good"))))
        assertFalse(
            Engine.isCorrect(Fixtures.dragToTarget, Answer.Placed(mapOf("joint1" to "cold", "joint2" to "good"))),
        )
    }

    @Test
    fun setValueAcceptsTheToleranceEdges() {
        assertTrue(Engine.isCorrect(Fixtures.setValue, Answer.Value(220.0)))
        assertTrue(Engine.isCorrect(Fixtures.setValue, Answer.Value(210.0)))
        assertTrue(Engine.isCorrect(Fixtures.setValue, Answer.Value(230.0)))
        assertFalse(Engine.isCorrect(Fixtures.setValue, Answer.Value(230.5)))
    }

    @Test
    fun holdAcceptsTheWindowEdges() {
        assertTrue(Engine.isCorrect(Fixtures.hold, Answer.Released(0.7f)))
        assertTrue(Engine.isCorrect(Fixtures.hold, Answer.Released(0.9f)))
        assertFalse(Engine.isCorrect(Fixtures.hold, Answer.Released(0.5f)))
        assertFalse(Engine.isCorrect(Fixtures.hold, Answer.Released(1.0f)))
    }

    @Test
    fun checklistNeedsEveryItem() {
        assertTrue(Engine.isCorrect(Fixtures.checklist, Answer.Checked(setOf("x", "y"))))
        assertFalse(Engine.isCorrect(Fixtures.checklist, Answer.Checked(setOf("x"))))
    }

    @Test
    fun wrongAnswerTypeIsAProgrammingError() {
        assertFailsWith<IllegalArgumentException> {
            Engine.isCorrect(Fixtures.order, Answer.Tapped("fault"))
        }
    }
}
