package io.github.me7aben.knack.history

import androidx.room3.Room
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.results.ResultsFixtures
import io.github.me7aben.knack.scoring.GradeScale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoomAttemptHistoryTest {
    private val database = openDatabase(Room.inMemoryDatabaseBuilder<KnackDatabase>())
    private val history = RoomAttemptHistory(database.attempts())

    @AfterTest
    fun close() = database.close()

    @Test
    fun startsEmpty() =
        runTest {
            assertEquals(emptyList(), history.attempts.first())
        }

    @Test
    fun savedAttemptsComeBackNewestFirst() =
        runTest {
            val practice = ResultRecord.from(ResultsFixtures.hintAndMistake(), "", GradeScale.Twenty)
            val exam = ResultRecord.from(ResultsFixtures.hintAndMistake(mode = Mode.Exam), "", GradeScale.Twenty)
            history.save(practice, LocalStamp(ResultsFixtures.T0, -300))
            history.save(exam, LocalStamp(ResultsFixtures.T0 + 60_000, -300))

            val attempts = history.attempts.first()
            assertEquals(listOf(Mode.Exam, Mode.Practice), attempts.map { it.mode })
            val newest = attempts.first()
            assertEquals("rj45-t568b", newest.procedureId)
            assertEquals(exam.percent, newest.percent)
            assertEquals(exam.completed, newest.completed)
            assertEquals(LocalStamp(ResultsFixtures.T0 + 60_000, -300), newest.at)
            assertTrue(attempts[0].id > attempts[1].id)
        }

    @Test
    fun keepsTheWholeRecordForLaterExports() =
        runTest {
            val record = ResultRecord.from(ResultsFixtures.clean(), "", GradeScale.Percent)
            history.save(record, LocalStamp(ResultsFixtures.T0, 0))

            val stored =
                database
                    .attempts()
                    .observeAll()
                    .first()
                    .single()
                    .record
            assertEquals(record, Json.decodeFromString(ResultRecord.serializer(), stored))
        }
}
