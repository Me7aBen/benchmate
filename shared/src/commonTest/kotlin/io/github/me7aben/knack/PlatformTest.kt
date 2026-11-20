package io.github.me7aben.knack

import kotlin.test.Test
import kotlin.test.assertTrue

class PlatformTest {
    @Test
    fun platformHasAName() {
        assertTrue(currentPlatform().name.isNotBlank())
    }
}
