package io.github.me7aben.knack.engine

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The trace is the contract between platforms: these tests run on the JVM, Android and iOS targets,
 * and the golden text must come out the same on all of them.
 */
class TraceTest {
    private val golden =
        """
        {"type":"started","procedureId":"sample","mode":"Practice","atMillis":0}
        {"type":"answered","stepId":"order","verdict":"Correct","wrongIds":[],"atMillis":1000}
        {"type":"stepDone","stepId":"order","passed":true,"atMillis":1000}
        {"type":"answered","stepId":"tap","verdict":"Correct","wrongIds":[],"atMillis":2000}
        {"type":"stepDone","stepId":"tap","passed":true,"atMillis":2000}
        {"type":"answered","stepId":"sequence","verdict":"Correct","wrongIds":[],"atMillis":3000}
        {"type":"stepDone","stepId":"sequence","passed":true,"atMillis":3000}
        {"type":"answered","stepId":"drag","verdict":"Correct","wrongIds":[],"atMillis":4000}
        {"type":"stepDone","stepId":"drag","passed":true,"atMillis":4000}
        {"type":"answered","stepId":"value","verdict":"Correct","wrongIds":[],"atMillis":5000}
        {"type":"stepDone","stepId":"value","passed":true,"atMillis":5000}
        {"type":"answered","stepId":"hold","verdict":"Correct","wrongIds":[],"atMillis":6000}
        {"type":"stepDone","stepId":"hold","passed":true,"atMillis":6000}
        {"type":"answered","stepId":"check","verdict":"Correct","wrongIds":[],"atMillis":7000}
        {"type":"stepDone","stepId":"check","passed":true,"atMillis":7000}
        {"type":"finished","atMillis":7000}
        """.trimIndent()

    @Test
    fun happyPathMatchesTheGoldenTrace() {
        val state = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure()))
        assertEquals(golden, Trace.encode(state.events))
    }

    @Test
    fun sameAnswersGiveTheSameTrace() {
        val first = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure()))
        val second = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure()))
        assertEquals(Trace.encode(first.events), Trace.encode(second.events))
    }

    @Test
    fun traceCanBeReadBack() {
        val events = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure())).events
        assertEquals(events, Trace.decode(Trace.encode(events)))
    }

    @Test
    fun wrongIdsAreSortedInTheTrace() {
        val state =
            Engine.reduce(
                Engine.reduce(Engine.newPractice(Fixtures.procedure()), PracticeAction.Start(0)),
                PracticeAction.Submit("order", Answer.Ordered(listOf("c", "a", "b")), 10),
            )
        val answered = state.events.last() as PracticeEvent.Answered
        assertEquals(listOf("a", "b", "c"), answered.wrongIds)
    }
}
