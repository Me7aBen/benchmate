package io.github.me7aben.knack.scoring

import kotlin.test.Test
import kotlin.test.assertEquals

class GradeScaleTest {
    @Test
    fun percent() {
        assertEquals("85%", GradeScale.Percent.format(85))
        assertEquals("100%", GradeScale.Percent.format(140))
    }

    @Test
    fun twentyRoundsHalfUp() {
        assertEquals("17/20", GradeScale.Twenty.format(85))
        assertEquals("18/20", GradeScale.Twenty.format(88)) // 17.6
        assertEquals("14/20", GradeScale.Twenty.format(70))
        assertEquals("0/20", GradeScale.Twenty.format(0))
        assertEquals("20/20", GradeScale.Twenty.format(100))
    }

    @Test
    fun letters() {
        assertEquals("A", GradeScale.Letter.format(90))
        assertEquals("B", GradeScale.Letter.format(89))
        assertEquals("C", GradeScale.Letter.format(70))
        assertEquals("D", GradeScale.Letter.format(60))
        assertEquals("F", GradeScale.Letter.format(59))
    }
}
