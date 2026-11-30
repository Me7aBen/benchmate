package io.github.me7aben.knack.desktop.live

import io.github.me7aben.knack.live.CATALOG_PATH
import io.github.me7aben.knack.live.OfferedKit
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.TeacherKit
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * The teacher's kits for the phones in [room]: `GET /catalog` lists them and `GET /catalog/{id}`
 * serves one `procedure.json`. Both need the room code (`?room=0427`), like joining the room does.
 */
internal fun Route.catalogRoutes(
    room: RoomCode,
    catalog: () -> List<TeacherKit>,
) {
    get(CATALOG_PATH) {
        if (!call.inRoom(room)) return@get call.respond(HttpStatusCode.NotFound)
        val offered = catalog().map { it.offered }
        call.respondText(
            Json.encodeToString(ListSerializer(OfferedKit.serializer()), offered),
            ContentType.Application.Json,
        )
    }
    get("$CATALOG_PATH/{id}") {
        val kit = catalog().firstOrNull { it.procedure.id == call.parameters["id"] }
        if (!call.inRoom(room) || kit == null) return@get call.respond(HttpStatusCode.NotFound)
        call.respondText(kit.json, ContentType.Application.Json)
    }
}

private fun ApplicationCall.inRoom(room: RoomCode): Boolean = RoomCode.parse(request.queryParameters["room"]) == room
