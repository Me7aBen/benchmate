package io.github.me7aben.knack.desktop.teacher

import io.github.me7aben.knack.editor.KitDraft
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TeacherKitFolderTest {
    @Test
    fun aSavedKitIsWrittenByItsIdAndOfferedRightAway() {
        val dir = Files.createTempDirectory("knack-kits").toFile()
        try {
            val folder = TeacherKitFolder(dir)
            assertEquals(emptyList(), folder.kits.value)

            val file = folder.save(KitDraft.template).getOrThrow()

            assertEquals("my-new-kit.json", file.name)
            assertEquals(listOf("my-new-kit"), folder.kits.value.map { it.procedure.id })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aKitWithProblemsIsNeverWritten() {
        val dir = Files.createTempDirectory("knack-kits").toFile()
        try {
            val folder = TeacherKitFolder(dir)

            assertTrue(folder.save("{ broken").isFailure)
            assertEquals(emptyList(), folder.files())
        } finally {
            dir.deleteRecursively()
        }
    }
}
