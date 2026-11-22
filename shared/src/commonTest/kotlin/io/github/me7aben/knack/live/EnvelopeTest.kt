package io.github.me7aben.knack.live

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class EnvelopeTest {
    @Test
    fun roundTripKeepsTypePayloadAndAddresses() {
        val original = Envelope(MessageType.PING, buildJsonObject { put("nonce", 7) }, from = "c1", to = "c2")
        val back = Envelope.fromJson(original.toJson())
        assertEquals(original, back)
        assertEquals(
            7,
            back!!
                .payload.jsonObject["nonce"]!!
                .jsonPrimitive.int,
        )
    }

    @Test
    fun missingFieldsTakeTheirDefaultsAndNullsAreNotSent() {
        val json = Envelope(MessageType.LEFT).toJson()
        assertFalse("from" in json || "to" in json, json)
        val back = Envelope.fromJson("""{"type":"left"}""")
        assertEquals(Envelope(MessageType.LEFT, JsonNull), back)
    }

    @Test
    fun unknownFieldsFromNewerAppsAreIgnored() {
        val back = Envelope.fromJson("""{"type":"ping","payload":{"nonce":1},"priority":"high"}""")
        assertEquals(MessageType.PING, back?.type)
    }

    @Test
    fun malformedMessagesAreNullNotCrashes() {
        assertNull(Envelope.fromJson("not json"))
        assertNull(Envelope.fromJson("""{"payload":{}}"""), "type is required")
        assertNull(Envelope.fromJson(""))
    }
}
