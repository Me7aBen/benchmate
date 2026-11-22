package io.github.me7aben.knack.ui.interaction

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals

class DialGeometryTest {
    private val range = 0f..10f
    private val center = Offset(100f, 100f)

    @Test
    fun valuesMapToAngles() {
        assertEquals(135f, dialAngleFor(0f, range))
        assertEquals(270f, dialAngleFor(5f, range)) // straight up
        assertEquals(405f, dialAngleFor(10f, range))
        assertEquals(405f, dialAngleFor(99f, range), "out-of-range values are clamped")
    }

    @Test
    fun pointerPositionsMapToValues() {
        assertEquals(5f, dialValueAt(Offset(100f, 0f), center, range), absoluteTolerance = 0.01f) // top
        // Left is 45° into the 270° sweep; right is 225° into it.
        assertEquals(10f * 45 / 270, dialValueAt(Offset(0f, 100f), center, range), absoluteTolerance = 0.01f)
        assertEquals(10f * 225 / 270, dialValueAt(Offset(200f, 100f), center, range), absoluteTolerance = 0.01f)
    }

    @Test
    fun deadZoneSticksToTheClosestEnd() {
        assertEquals(0f, dialValueAt(Offset(90f, 200f), center, range), "just left of bottom → min")
        assertEquals(10f, dialValueAt(Offset(110f, 200f), center, range), "just right of bottom → max")
    }

    @Test
    fun stepsSnapTheValue() {
        assertEquals(3.5f, snapToStep(3.37f, range, step = 0.5f))
        assertEquals(10f, snapToStep(12f, range, step = 0.5f))
        assertEquals(3.37f, snapToStep(3.37f, range, step = 0f))
        assertEquals(5f, dialValueAt(Offset(101f, 0f), center, range, step = 1f))
    }

    @Test
    fun valuesAreFormattedWithTheStepDecimals() {
        assertEquals("12", formatValue(12.4f, step = 1f))
        assertEquals("2.5", formatValue(2.46f, step = 0.1f))
        assertEquals("0.05", formatValue(0.049f, step = 0.01f))
        assertEquals("-1.5", formatValue(-1.5f, step = 0.5f))
        assertEquals("3.00", formatValue(3f, step = 0f))
    }
}
