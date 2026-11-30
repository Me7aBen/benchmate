package io.github.me7aben.knack.desktop.teacher

import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.results.GradebookCsv
import io.github.me7aben.knack.results.GradebookFormat
import io.github.me7aben.knack.results.XapiStatements
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Saves a live class for the LMS: a gradebook CSV for Canvas, one for Moodle, and the xAPI statements
 * of every attempt (the body an LRS takes on `POST /statements`). Nothing leaves the computer.
 */
object ClassExport {
    const val CANVAS_FILE = "canvas-gradebook.csv"
    const val MOODLE_FILE = "moodle-grades.csv"
    const val XAPI_FILE = "xapi-statements.json"

    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")

    /** `~/Downloads/Knack/<procedure>-<date>-<time>`, a new folder for each export. */
    fun defaultFolder(
        procedureId: String,
        now: LocalDateTime = LocalDateTime.now(),
        home: File = File(System.getProperty("user.home")),
    ): File = File(home, "Downloads/Knack/$procedureId-${now.format(stamp)}")

    /** Writes the three files into [folder] (created if needed) and returns them. */
    fun write(
        results: List<ClassResult>,
        folder: File,
    ): List<File> {
        folder.mkdirs()
        val records = results.map { it.record }
        val xapi = XapiStatements()
        val statements = results.flatMap { result -> statementsOf(xapi, result) }
        return listOf(
            File(folder, CANVAS_FILE).apply { writeText(GradebookCsv(GradebookFormat.Canvas).write(records)) },
            File(folder, MOODLE_FILE).apply { writeText(GradebookCsv(GradebookFormat.Moodle).write(records)) },
            File(folder, XAPI_FILE).apply { writeText(xapi.toJson(statements)) },
        )
    }

    // A trace that does not match its record (an older or modified app) still counts in the gradebook,
    // but gets no statements: xAPI ids are derived from the trace.
    private fun statementsOf(
        xapi: XapiStatements,
        result: ClassResult,
    ) = try {
        xapi.build(result.events, result.record)
    } catch (_: IllegalArgumentException) {
        emptyList()
    }
}
