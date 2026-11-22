package io.github.me7aben.knack.ui.interaction

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TapZoneTest {
    private val size = Size(1000f, 500f)
    private val left = TapZone("left", 0.1f, 0.1f, 0.3f, 0.5f)
    private val right = TapZone("right", 0.6f, 0.1f, 0.9f, 0.5f)

    @Test
    fun tapInsideAZoneHitsIt() {
        assertEquals(left, hitTest(listOf(left, right), Offset(200f, 150f), size, minTouch = 0f))
    }

    @Test
    fun tapOutsideEveryZoneHitsNothing() {
        assertNull(hitTest(listOf(left, right), Offset(450f, 400f), size, minTouch = 0f))
    }

    @Test
    fun tinyZoneIsEnlargedToTheMinimumTouchSize() {
        val pin = TapZone("pin", 0.50f, 0.50f, 0.51f, 0.51f) // 10 x 5 px, center (505, 252.5)
        assertNull(hitTest(listOf(pin), Offset(530f, 252f), size, minTouch = 0f))
        assertEquals(pin, hitTest(listOf(pin), Offset(530f, 252f), size, minTouch = 60f))
    }

    @Test
    fun overlappingEnlargedZonesPickTheClosestCenter() {
        val a = TapZone("a", 0.40f, 0.5f, 0.41f, 0.51f) // center x = 405
        val b = TapZone("b", 0.44f, 0.5f, 0.45f, 0.51f) // center x = 445
        val y = 252f
        assertEquals(a, hitTest(listOf(a, b), Offset(420f, y), size, minTouch = 80f))
        assertEquals(b, hitTest(listOf(a, b), Offset(430f, y), size, minTouch = 80f))
    }

    @Test
    fun zoneOutsideTheImageIsRejected() {
        assertFailsWith<IllegalArgumentException> { TapZone("bad", 0.5f, 0.5f, 1.2f, 0.6f) }
        assertFailsWith<IllegalArgumentException> { TapZone("flat", 0.5f, 0.5f, 0.5f, 0.6f) }
    }
}
