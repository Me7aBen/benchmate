package io.github.me7aben.knack.desktop.teacher

import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.results.XapiStatements
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClassExportTest {
    private val procedure = runBlocking { (BundledKits.load(BundledKits.rj45) as KitState.Ready).procedure }

    private fun result(learner: String): ClassResult {
        val state = Engine.reduce(Engine.newPractice(procedure, Mode.Exam), PracticeAction.Start(1_000))
        return ClassResult.of(state, ResultRecord.from(state, learner, GradeScale.Twenty))
    }

    @Test
    fun writesBothGradebooksAndTheStatements() {
        val folder = Files.createTempDirectory("knack-export").toFile()
        try {
            val files = ClassExport.write(listOf(result("Ana"), result("Luis")), File(folder, "class"))

            assertEquals(
                listOf(ClassExport.CANVAS_FILE, ClassExport.MOODLE_FILE, ClassExport.XAPI_FILE),
                files.map { it.name },
            )
            val canvas = files[0].readLines()
            assertTrue(canvas[0].startsWith("Student,ID,SIS User ID"), canvas[0])
            assertTrue(canvas.any { it.startsWith("Ana,") } && canvas.any { it.startsWith("Luis,") }, canvas.toString())
            val statements = XapiStatements().fromJson(files[2].readText())
            assertEquals(2, statements.size, "one attempted statement per learner")
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun aTraceThatDoesNotMatchItsRecordStillGetsAGrade() {
        val folder = Files.createTempDirectory("knack-export").toFile()
        try {
            val broken = result("Ana").copy(trace = "")
            val files = ClassExport.write(listOf(broken), folder)

            assertTrue(files[1].readText().contains("Ana"))
            assertEquals(emptyList(), XapiStatements().fromJson(files[2].readText()))
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun eachExportGoesToItsOwnDatedFolderInDownloads() {
        val folder = ClassExport.defaultFolder("rj45-t568b", LocalDateTime.of(2026, 11, 28, 9, 5), File("/home/t"))

        assertEquals(File("/home/t/Downloads/Knack/rj45-t568b-2026-11-28-0905"), folder)
    }
}
