package io.github.me7aben.knack.live

import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.PackageLoader
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.results.Sha1
import io.github.me7aben.knack.results.toHex
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** Where the teacher's desktop lists its kits; `/catalog/{id}` serves one `procedure.json`. */
const val CATALOG_PATH = "/catalog"

private const val VERSION_CHARS = 16

/**
 * A kit the teacher offers in the room: enough to list it, plus a [version] (a hash of its
 * `procedure.json`) so a phone knows when its copy is old.
 */
@Serializable
data class OfferedKit(
    val procedureId: String,
    val title: LocalizedText,
    val steps: Int,
    val version: String,
)

/** A kit on the teacher's computer: the [procedure] and the [json] it was read from. */
class TeacherKit(
    val procedure: Procedure,
    val json: String,
) {
    val offered: OfferedKit
        get() = OfferedKit(procedure.id, procedure.title, procedure.steps.size, versionOf(json))
}

/** The version of a `procedure.json`: the first 16 hex characters of its SHA-1. */
fun versionOf(procedureJson: String): String =
    Sha1.digest(procedureJson.encodeToByteArray()).toHex().take(VERSION_CHARS)

/**
 * The kits a phone should download from [offered]: the ones it does not have yet and the ones whose
 * saved copy is older. Kits bundled with the app ([bundledIds]) are never replaced.
 */
fun kitsToFetch(
    offered: List<OfferedKit>,
    saved: List<SavedKit>,
    bundledIds: Set<String>,
): List<OfferedKit> {
    val versions = saved.associate { it.procedureId to versionOf(it.procedureJson) }
    return offered.filter { it.procedureId !in bundledIds && versions[it.procedureId] != it.version }
}

/** The kit in [json] if it loads (no images: kits shared in a class are text only for now). */
fun teacherKitOf(json: String): TeacherKit? =
    (PackageLoader.load(json, files = emptySet()) as? LoadResult.Loaded)?.let { TeacherKit(it.procedure, json) }

/**
 * The phone's side of the teacher's catalog, over plain HTTP on the room's address. Optional like the
 * rest of the live class (decision 22): any failure means "no catalog now" and returns null.
 */
class TeacherCatalog(
    httpClient: () -> HttpClient = ::liveHttpClient,
) {
    private val http by lazy(httpClient)

    /** What the teacher in [link]'s room offers, or null if it cannot be reached. */
    suspend fun list(link: JoinLink): List<OfferedKit>? =
        fetch(link, CATALOG_PATH)?.let { text ->
            try {
                LiveJson.decodeFromString(ListSerializer(OfferedKit.serializer()), text)
            } catch (_: IllegalArgumentException) {
                null
            }
        }

    /** The `procedure.json` of [procedureId], or null. */
    suspend fun procedureJson(
        link: JoinLink,
        procedureId: String,
    ): String? = fetch(link, "$CATALOG_PATH/$procedureId")

    @Suppress("TooGenericExceptionCaught")
    private suspend fun fetch(
        link: JoinLink,
        path: String,
    ): String? =
        try {
            val response = http.get("http://${link.host}:${link.port}$path?room=${link.room.digits}")
            if (response.status.isSuccess()) response.bodyAsText() else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}

/**
 * Brings the teacher's kits to this device and keeps them in [shelf]. A kit that does not load, or
 * whose id is not the one offered, is skipped: practice never runs on a broken package.
 */
class TeacherKitSync(
    private val catalog: TeacherCatalog,
    private val shelf: KitShelf,
    private val nowMillis: () -> Long,
) {
    /** Downloads what [link]'s teacher offers and this device lacks or has old; returns the ids saved. */
    suspend fun sync(
        link: JoinLink,
        bundledIds: Set<String>,
    ): List<String> {
        val offered = catalog.list(link) ?: return emptyList()
        return kitsToFetch(offered, shelf.kits.first(), bundledIds).mapNotNull { kit ->
            val json = catalog.procedureJson(link, kit.procedureId)
            if (json == null || teacherKitOf(json)?.procedure?.id != kit.procedureId) {
                null
            } else {
                shelf.save(SavedKit(kit.procedureId, json), nowMillis())
                kit.procedureId
            }
        }
    }
}
