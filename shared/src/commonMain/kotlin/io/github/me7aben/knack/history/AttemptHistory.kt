package io.github.me7aben.knack.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** A saved attempt, as the screens read it. */
data class Attempt(
    val id: Long,
    val procedureId: String,
    val mode: Mode,
    val at: LocalStamp,
    val completed: Boolean,
    val passed: Boolean,
    val percent: Int,
    val criticalErrors: Int,
)

/** The attempts made on this device. Offline only: no server, no account (decision 22). */
interface AttemptHistory {
    /** Every attempt, newest first, updated after each [save]. */
    val attempts: Flow<List<Attempt>>

    suspend fun save(
        record: ResultRecord,
        at: LocalStamp,
    )
}

/** [AttemptHistory] on the app's Room database. */
class RoomAttemptHistory(
    private val dao: AttemptDao,
) : AttemptHistory {
    override val attempts: Flow<List<Attempt>> = dao.observeAll().map { rows -> rows.map { it.toAttempt() } }

    override suspend fun save(
        record: ResultRecord,
        at: LocalStamp,
    ) {
        dao.insert(
            AttemptEntity(
                procedureId = record.procedureId,
                mode = record.mode.name,
                savedAtMillis = at.epochMillis,
                utcOffsetMinutes = at.utcOffsetMinutes,
                completed = record.completed,
                passed = record.passed,
                percent = record.percent,
                points = record.points,
                maxPoints = record.maxPoints,
                criticalErrors = record.criticalErrors,
                traceHash = record.traceHash,
                record = RecordJson.encodeToString(ResultRecord.serializer(), record),
            ),
        )
    }

    private fun AttemptEntity.toAttempt() =
        Attempt(
            id = id,
            procedureId = procedureId,
            mode = Mode.entries.firstOrNull { it.name == mode } ?: Mode.Practice,
            at = LocalStamp(savedAtMillis, utcOffsetMinutes),
            completed = completed,
            passed = passed,
            percent = percent,
            criticalErrors = criticalErrors,
        )

    private companion object {
        val RecordJson = Json { encodeDefaults = true }
    }
}

/** Opens [builder] with the bundled SQLite, so every platform runs the same SQLite version. */
fun openDatabase(builder: RoomDatabase.Builder<KnackDatabase>): KnackDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** A builder for the database file in this platform's app data folder. */
@Composable
internal expect fun rememberDatabaseBuilder(): () -> RoomDatabase.Builder<KnackDatabase>

/** One database per process, opened on first use. */
private object SharedDatabase {
    private var database: KnackDatabase? = null

    fun get(builder: () -> RoomDatabase.Builder<KnackDatabase>): KnackDatabase =
        database ?: openDatabase(builder()).also { database = it }
}

/** The device's attempt history, shared by every screen. */
@Composable
fun rememberAttemptHistory(): AttemptHistory {
    val builder = rememberDatabaseBuilder()
    return remember { RoomAttemptHistory(SharedDatabase.get(builder).attempts()) }
}

/** The kits this device got from teachers, shared by every screen. */
@Composable
fun rememberKitShelf(): KitShelf {
    val builder = rememberDatabaseBuilder()
    return remember { RoomKitShelf(SharedDatabase.get(builder).kits()) }
}

internal const val DATABASE_FILE = "knack.db"
