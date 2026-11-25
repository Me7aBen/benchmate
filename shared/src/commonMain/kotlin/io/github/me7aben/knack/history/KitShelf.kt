package io.github.me7aben.knack.history

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A kit saved on this device, as the `procedure.json` it arrived with. */
data class SavedKit(
    val procedureId: String,
    val procedureJson: String,
)

/** The kits this device got from a teacher. They stay after the class, so they open offline. */
interface KitShelf {
    /** Every saved kit, oldest first. */
    val kits: Flow<List<SavedKit>>

    /** Saves [kit], replacing an older copy of the same procedure; [atMillis] is the wall clock. */
    suspend fun save(
        kit: SavedKit,
        atMillis: Long,
    )
}

/** [KitShelf] on the app's Room database. */
class RoomKitShelf(
    private val dao: KitDao,
) : KitShelf {
    override val kits: Flow<List<SavedKit>> =
        dao.observeAll().map { rows -> rows.map { SavedKit(it.procedureId, it.procedureJson) } }

    override suspend fun save(
        kit: SavedKit,
        atMillis: Long,
    ) = dao.upsert(KitEntity(kit.procedureId, kit.procedureJson, atMillis))
}
