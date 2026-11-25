package io.github.me7aben.knack.desktop.teacher

import io.github.me7aben.knack.editor.DraftCheck
import io.github.me7aben.knack.editor.KitDraft
import io.github.me7aben.knack.live.TeacherKit
import io.github.me7aben.knack.live.teacherKitOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

/** One file in the teacher's folder, with its text as it is on disk. */
data class KitFile(
    val file: File,
    val text: String,
) {
    val id: String get() = file.nameWithoutExtension
}

/**
 * The teacher's own kits: one `<procedure id>.json` per kit in [dir]. The editor writes here and the
 * live room offers every kit that loads ([kits]) to the phones. By default `~/Documents/Knack/kits`;
 * the `knack.kits.dir` system property points elsewhere (tests use it).
 */
class TeacherKitFolder(
    val dir: File = defaultDir(),
) {
    private val mutableKits = MutableStateFlow(readKits())

    /** The kits that load, sorted by id. Updated after every [save] and [refresh]. */
    val kits: StateFlow<List<TeacherKit>> = mutableKits.asStateFlow()

    /** Every `.json` file in the folder, including the ones that do not load yet. */
    fun files(): List<KitFile> =
        dir
            .listFiles { file -> file.isFile && file.extension == "json" }
            .orEmpty()
            .sortedBy { it.name }
            .mapNotNull { file ->
                try {
                    KitFile(file, file.readText())
                } catch (_: IOException) {
                    null
                }
            }

    fun refresh() {
        mutableKits.value = readKits()
    }

    /**
     * Writes [json] as `<id>.json` if it is a kit every phone can open; returns the file. An invalid
     * kit is never written, so the folder only fills with kits the room can offer.
     */
    fun save(json: String): Result<File> {
        val check = KitDraft.check(json)
        if (check !is DraftCheck.Ready) return Result.failure(IllegalArgumentException("the kit has problems to fix"))
        return try {
            dir.mkdirs()
            val file = File(dir, "${check.procedure.id}.json").apply { writeText(json) }
            refresh()
            Result.success(file)
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    private fun readKits(): List<TeacherKit> = files().mapNotNull { teacherKitOf(it.text) }.sortedBy { it.procedure.id }

    companion object {
        const val DIR_PROPERTY = "knack.kits.dir"

        fun defaultDir(): File =
            System.getProperty(DIR_PROPERTY)?.let(::File)
                ?: File(System.getProperty("user.home"), "Documents/Knack/kits")
    }
}
