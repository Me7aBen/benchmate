package io.github.me7aben.knack.live

import kotlin.test.Test
import kotlin.test.assertEquals

class ReconnectTest {
    @Test
    fun retriesBackOffThenStayAtTenSeconds() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 10_000L, 10_000L), (1..6).map(::reconnectDelayMillis))
    }
}
