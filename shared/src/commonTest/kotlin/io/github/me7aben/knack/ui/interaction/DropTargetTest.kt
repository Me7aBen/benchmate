package io.github.me7aben.knack.ui.interaction

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DropTargetTest {
    private val areas =
        mapOf(
            "good" to Rect(0f, 0f, 100f, 100f),
            "cold" to Rect(120f, 0f, 220f, 100f),
        )

    @Test
    fun pointInsideAnAreaDropsThere() {
        assertEquals("cold", dropTargetAt(areas, Offset(150f, 50f), snap = 0f))
    }

    @Test
    fun pointNearAnAreaIsPulledInByTheMagnet() {
        assertNull(dropTargetAt(areas, Offset(50f, 115f), snap = 0f))
        assertEquals("good", dropTargetAt(areas, Offset(50f, 115f), snap = 20f))
    }

    @Test
    fun betweenTwoAreasTheClosestCenterWins() {
        assertEquals("good", dropTargetAt(areas, Offset(108f, 50f), snap = 20f))
        assertEquals("cold", dropTargetAt(areas, Offset(113f, 50f), snap = 20f))
    }

    @Test
    fun farFromEveryAreaDropsNowhere() {
        assertNull(dropTargetAt(areas, Offset(400f, 400f), snap = 24f))
    }
}
