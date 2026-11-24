package io.github.me7aben.knack.ui.buddy

import kotlin.test.Test
import kotlin.test.assertEquals

class BuddySpeechTest {
    @Test
    fun aShortMessageStaysFourSeconds() {
        assertEquals(4_000L, speechMillis("Look at slot 3."))
    }

    @Test
    fun longerMessagesStayLongerAtAQuarterSecondPerWord() {
        assertEquals(5_000L, speechMillis(List(20) { "word" }.joinToString(" ")))
    }

    @Test
    fun noMessageStaysMoreThanTwelveSeconds() {
        assertEquals(12_000L, speechMillis(List(200) { "word" }.joinToString(" ")))
    }
}
