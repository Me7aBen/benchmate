package io.github.me7aben.knack.live

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/**
 * Every message of the live class, both ways: a [type] and a JSON [payload] whose shape depends on
 * the type. It knows nothing about procedures yet. The server fills [from] (the sender's client id);
 * [to] picks one receiver, or everyone in the room when null.
 */
@Serializable
data class Envelope(
    val type: String,
    val payload: JsonElement = JsonNull,
    val from: String? = null,
    val to: String? = null,
) {
    fun toJson(): String = LiveJson.encodeToString(serializer(), this)

    companion object {
        /** The envelope in [text], or null if it is not one (malformed messages are ignored, never fatal). */
        fun fromJson(text: String): Envelope? =
            try {
                LiveJson.decodeFromString(serializer(), text)
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}

/** Message types used by the transport itself. Practice messages will add their own. */
object MessageType {
    /**
     * Server → client right after joining:
     * `{ "clientId": "c3", "room": "0427", "members": [{ "clientId": "c1", "name": "Ana" }] }`
     * (`members` are the others already in the room).
     */
    const val WELCOME = "welcome"

    /** Server → room when someone joins: `{ "clientId": "c2", "name": "Ana" }`. */
    const val JOINED = "joined"

    /** Server → room when someone leaves: `{ "clientId": "c2" }`. */
    const val LEFT = "left"

    /** Anyone → anyone: `{ "nonce": 7 }`. The receiver answers with [PONG] and the same payload. */
    const val PING = "ping"
    const val PONG = "pong"
}

/** Lenient JSON: unknown fields are skipped, so older and newer apps can talk to each other. */
internal val LiveJson =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
