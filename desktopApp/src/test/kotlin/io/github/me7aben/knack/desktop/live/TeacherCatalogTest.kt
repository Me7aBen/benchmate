package io.github.me7aben.knack.desktop.live

import io.github.me7aben.knack.editor.KitDraft
import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.TeacherCatalog
import io.github.me7aben.knack.live.TeacherKitSync
import io.github.me7aben.knack.live.teacherKitOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The teacher's kits travel from the desktop to a phone's shelf over the real room server. */
class TeacherCatalogTest {
    private val room = RoomCode.parse("0427")!!
    private val kit = teacherKitOf(KitDraft.template)!!

    private class MemoryShelf : KitShelf {
        override val kits = MutableStateFlow<List<SavedKit>>(emptyList())

        override suspend fun save(
            kit: SavedKit,
            atMillis: Long,
        ) = kits.update { saved -> saved.filterNot { it.procedureId == kit.procedureId } + kit }
    }

    private fun withServer(block: suspend (JoinLink) -> Unit) =
        runBlocking {
            val offered = MutableStateFlow(listOf(kit))
            val server = LiveServer(room, ServerSocket(0).use { it.localPort }) { offered.value }
            server.start()
            try {
                block(JoinLink("127.0.0.1", server.port, room))
            } finally {
                server.close()
            }
        }

    @Test
    fun aPhoneInTheRoomListsAndDownloadsTheTeachersKits() =
        withServer { link ->
            val catalog = TeacherCatalog()
            assertEquals(listOf(kit.offered), catalog.list(link))

            val shelf = MemoryShelf()
            val sync = TeacherKitSync(catalog, shelf) { 1_000L }
            assertEquals(listOf("my-new-kit"), sync.sync(link, bundledIds = emptySet()))
            assertEquals(
                KitDraft.template,
                shelf.kits.value
                    .single()
                    .procedureJson,
            )
            assertEquals(
                emptyList(),
                sync.sync(link, bundledIds = emptySet()),
                "an up-to-date kit is not downloaded again",
            )
        }

    @Test
    fun withoutTheRoomCodeTheCatalogStaysClosed() =
        withServer { link ->
            assertNull(TeacherCatalog().list(link.copy(room = RoomCode.parse("9999")!!)))
            assertNull(TeacherCatalog().procedureJson(link, "nothing-here"))
        }

    @Test
    fun aBundledKitIsNeverReplaced() =
        withServer { link ->
            val sync = TeacherKitSync(TeacherCatalog(), MemoryShelf()) { 1_000L }
            assertEquals(emptyList(), sync.sync(link, bundledIds = setOf("my-new-kit")))
        }
}
