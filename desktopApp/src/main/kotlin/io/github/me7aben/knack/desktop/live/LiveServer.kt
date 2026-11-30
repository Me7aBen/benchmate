package io.github.me7aben.knack.desktop.live

import io.github.me7aben.knack.live.ClassProgress
import io.github.me7aben.knack.live.Envelope
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LIVE_PATH
import io.github.me7aben.knack.live.MessageType
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.TEACHER_ID
import io.github.me7aben.knack.live.TeacherKit
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.ui.live.RoomNote
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.SocketException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Someone in the room, with the round trip of their last answer to the teacher's ping, how far they
 * are in the current practice and the record of their last finished one.
 */
data class Participant(
    val id: String,
    val name: String,
    val roundTripMillis: Long? = null,
    val progress: ClassProgress? = null,
    val lastResult: ResultRecord? = null,
)

private const val MAX_NAME = 40
private const val MAX_LOG = 100
private const val MAX_PENDING_PINGS = 20
private const val PING_PERIOD_MILLIS = 15_000L
private const val TIMEOUT_MILLIS = 30_000L
private const val STOP_GRACE_MILLIS = 300L
private const val STOP_TIMEOUT_MILLIS = 1_000L

/**
 * The teacher's live-class server: an embedded Ktor server on the local network with one room,
 * joined with [room]'s 4-digit code over a WebSocket at [LIVE_PATH]. It relays every message to the
 * whole room or to its [Envelope.to], and keeps the ones sent to the teacher ([TEACHER_ID]): pongs,
 * progress and finished attempts, which [liveClass] keeps. Phones download the teacher's kits from
 * [catalog] over plain HTTP on the same port (see [catalogRoutes]).
 */
class LiveServer(
    val room: RoomCode = RoomCode.random(),
    private val requestedPort: Int = JoinLink.DEFAULT_PORT,
    private val catalog: () -> List<TeacherKit> = { emptyList() },
) {
    private class Connection(
        val id: String,
        val name: String,
        val session: DefaultWebSocketServerSession,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connections = ConcurrentHashMap<String, Connection>()
    private val nextId = AtomicInteger()
    private val roundTrips = ConcurrentHashMap<String, Long>()
    private val pendingPings = ConcurrentHashMap<Long, TimeMark>()
    private val mutableParticipants = MutableStateFlow<List<Participant>>(emptyList())
    private val mutableLog = MutableStateFlow<List<RoomNote>>(emptyList())
    private var server: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    val participants: StateFlow<List<Participant>> = mutableParticipants.asStateFlow()
    val log: StateFlow<List<RoomNote>> = mutableLog.asStateFlow()

    /** The class in this room: start a procedure, follow the benches, collect the results. */
    val liveClass = LiveClass(broadcast = { broadcast(it) }, changed = { publish() }, note = { note(it) })

    /** The port actually in use, once started. */
    var port: Int = 0
        private set

    /** Starts listening on every network interface; returns the port. */
    suspend fun start(): Int {
        val engine =
            embeddedServer(CIO, port = requestedPort, host = "0.0.0.0") {
                install(WebSockets) {
                    pingPeriodMillis = PING_PERIOD_MILLIS
                    timeoutMillis = TIMEOUT_MILLIS
                }
                routing {
                    webSocket(LIVE_PATH) { serve(this) }
                    catalogRoutes(room, catalog)
                }
            }
        engine.start(wait = false)
        port =
            engine.engine
                .resolvedConnectors()
                .first()
                .port
        server = engine
        note(RoomNote.Opened(room.digits, port))
        return port
    }

    fun stop() {
        server?.stop(STOP_GRACE_MILLIS, STOP_TIMEOUT_MILLIS)
        server = null
        connections.clear()
        publish()
        note(RoomNote.Closed)
    }

    fun close() {
        stop()
        scope.cancel()
    }

    /** Pings everyone; each answer updates that participant's round trip. */
    fun pingAll() {
        val nonce = Random.nextLong()
        pendingPings[nonce] = TimeSource.Monotonic.markNow()
        if (pendingPings.size > MAX_PENDING_PINGS) pendingPings.keys.firstOrNull()?.let(pendingPings::remove)
        note(RoomNote.CheckedEveryone)
        broadcast(Envelope(MessageType.PING, buildJsonObject { put("nonce", nonce) }, from = TEACHER_ID))
    }

    private suspend fun serve(session: DefaultWebSocketServerSession) {
        val params = session.call.request.queryParameters
        if (RoomCode.parse(params["room"]) != room) {
            session.close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "unknown room"))
            return
        }
        val name = params["name"]?.trim()?.take(MAX_NAME)?.ifBlank { null } ?: "Guest"
        val connection = Connection("c${nextId.incrementAndGet()}", name, session)
        connections[connection.id] = connection
        publish()
        note(RoomNote.Joined(name))
        send(
            connection,
            Envelope(
                MessageType.WELCOME,
                buildJsonObject {
                    put("clientId", connection.id)
                    put("room", room.digits)
                    putJsonArray("members") {
                        connections.values.filter { it.id != connection.id }.forEach { other ->
                            addJsonObject {
                                put("clientId", other.id)
                                put("name", other.name)
                            }
                        }
                    }
                },
            ),
        )
        liveClass.welcome()?.let { send(connection, it) }
        broadcast(
            Envelope(
                MessageType.JOINED,
                buildJsonObject {
                    put("clientId", connection.id)
                    put("name", name)
                },
            ),
            except = connection.id,
        )
        try {
            for (frame in session.incoming) {
                if (frame is Frame.Text) {
                    Envelope
                        .fromJson(
                            frame.readText(),
                        )?.let { route(it.copy(from = connection.id), connection) }
                }
            }
        } finally {
            connections.remove(connection.id)
            roundTrips.remove(connection.id)
            liveClass.forget(connection.id)
            publish()
            note(RoomNote.Left(name))
            broadcast(Envelope(MessageType.LEFT, buildJsonObject { put("clientId", connection.id) }))
        }
    }

    private fun route(
        envelope: Envelope,
        sender: Connection,
    ) {
        if (envelope.to == TEACHER_ID) {
            if (envelope.type ==
                MessageType.PONG
            ) {
                recordPong(sender, envelope)
            } else {
                liveClass.keep(sender.id, sender.name, envelope)
            }
            return
        }
        val receiver = envelope.to?.let { connections[it] }
        note(RoomNote.Relayed(sender.name, receiver?.name, envelope.type))
        if (envelope.to == null) broadcast(envelope, except = sender.id) else receiver?.let { send(it, envelope) }
    }

    private fun recordPong(
        sender: Connection,
        envelope: Envelope,
    ) {
        val nonce = (envelope.payload as? JsonObject)?.get("nonce")?.jsonPrimitive?.longOrNull ?: return
        val mark = pendingPings[nonce] ?: return
        val millis = mark.elapsedNow().inWholeMilliseconds
        roundTrips[sender.id] = millis
        publish()
        note(RoomNote.Answered(sender.name, millis))
    }

    private fun broadcast(
        envelope: Envelope,
        except: String? = null,
    ) = connections.values.filter { it.id != except }.forEach { send(it, envelope) }

    private fun send(
        to: Connection,
        envelope: Envelope,
    ) {
        scope.launch { runCatching { to.session.send(Frame.Text(envelope.toJson())) } }
    }

    private fun publish() {
        mutableParticipants.value =
            connections.values
                .sortedBy {
                    it.id
                        .drop(
                            1,
                        ).toIntOrNull()
                }.map {
                    val (progress, lastResult) = liveClass.bench(it.id)
                    Participant(it.id, it.name, roundTrips[it.id], progress, lastResult)
                }
    }

    private fun note(line: RoomNote) = mutableLog.update { (it + line).takeLast(MAX_LOG) }
}

/** IPv4 addresses of this computer on the local network (Wi-Fi or cable), best first. */
fun localNetworkAddresses(): List<String> =
    try {
        NetworkInterface
            .getNetworkInterfaces()
            .toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .sortedByDescending { it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
    } catch (_: SocketException) {
        emptyList()
    }
