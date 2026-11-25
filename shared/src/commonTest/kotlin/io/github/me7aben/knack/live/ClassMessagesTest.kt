package io.github.me7aben.knack.live

import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.results.ResultsFixtures
import io.github.me7aben.knack.scoring.GradeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClassMessagesTest {
    private fun overTheWire(envelope: Envelope): Envelope = Envelope.fromJson(envelope.toJson())!!

    @Test
    fun aStartReachesThePhonesForEveryone() {
        val envelope = overTheWire(ClassStart("rj45-t568b", Mode.Exam).toEnvelope())

        assertNull(envelope.to)
        assertEquals(ClassStart("rj45-t568b", Mode.Exam), envelope.classStart())
    }

    @Test
    fun progressCountsFinishedStepsAndEveryWrongAnswer() {
        val state = ResultsFixtures.hintAndMistake()
        val envelope = overTheWire(ClassProgress.of(state).toEnvelope())

        assertEquals(TEACHER_ID, envelope.to)
        assertEquals(ClassProgress("rj45-t568b", Mode.Practice, 2, 2, 1), envelope.classProgress())
    }

    @Test
    fun aResultCarriesItsTraceSoTheTeacherCanRebuildIt() {
        val state = ResultsFixtures.hintAndMistake()
        val record = ResultRecord.from(state, "Lucía", GradeScale.Twenty)

        val result = overTheWire(ClassResult.of(state, record).toEnvelope()).classResult()!!

        assertEquals(record, result.record)
        assertEquals(record.traceHash, ResultRecord.traceHash(result.events))
    }

    @Test
    fun anotherTypeOrABrokenPayloadReadsAsNothing() {
        val start = ClassStart("rj45-t568b", Mode.Practice).toEnvelope()

        assertNull(start.classResult())
        assertNull(Envelope(ClassMessage.RESULT).classResult())
    }
}
