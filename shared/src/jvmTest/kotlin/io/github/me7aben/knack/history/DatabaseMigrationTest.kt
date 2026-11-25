package io.github.me7aben.knack.history

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** A device that saved attempts with version 1 keeps them after the update that added kits. */
class DatabaseMigrationTest {
    private val schemas = File("schemas/io.github.me7aben.knack.history.KnackDatabase")

    /** Creates a version 1 database at [path] from its exported schema, with one attempt in it. */
    private fun createVersion1(path: String) {
        val database = Json.parseToJsonElement(File(schemas, "1.json").readText()).jsonObject["database"]!!.jsonObject
        val sql =
            database["entities"]!!.jsonArray.flatMap { entity ->
                val table = entity.jsonObject["tableName"]!!.jsonPrimitive.content
                val indices =
                    entity.jsonObject["indices"]
                        ?.jsonArray
                        .orEmpty()
                        .map { it.jsonObject["createSql"]!! }
                (
                    listOf(
                        entity.jsonObject["createSql"]!!,
                    ) + indices
                ).map { it.jsonPrimitive.content.replace("\${TABLE_NAME}", table) }
            } + database["setupQueries"]!!.jsonArray.map { it.jsonPrimitive.content }
        BundledSQLiteDriver().open(path).use { connection ->
            sql.forEach(connection::execSQL)
            connection.execSQL(
                "INSERT INTO attempts (procedureId, mode, savedAtMillis, utcOffsetMinutes, completed, passed, " +
                    "percent, points, maxPoints, criticalErrors, traceHash, record) " +
                    "VALUES ('rj45-t568b', 'Exam', 1000, -300, 1, 1, 90, 9, 10, 0, 'abc', '{}')",
            )
            connection.execSQL("PRAGMA user_version = 1")
        }
    }

    @Test
    fun version1AttemptsSurviveAndKitsCanBeSaved() =
        runTest {
            val dir = Files.createTempDirectory("knack-db").toFile()
            try {
                val path = File(dir, DATABASE_FILE).absolutePath
                createVersion1(path)

                val database = openDatabase(Room.databaseBuilder<KnackDatabase>(name = path))
                try {
                    val attempts = RoomAttemptHistory(database.attempts()).attempts.first()
                    assertEquals(listOf("rj45-t568b"), attempts.map { it.procedureId })

                    val shelf = RoomKitShelf(database.kits())
                    shelf.save(SavedKit("my-kit", "{}"), atMillis = 2_000)
                    assertEquals(listOf(SavedKit("my-kit", "{}")), shelf.kits.first())
                } finally {
                    database.close()
                }
            } finally {
                dir.deleteRecursively()
            }
        }
}
