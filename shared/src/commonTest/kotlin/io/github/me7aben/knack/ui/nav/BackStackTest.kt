package io.github.me7aben.knack.ui.nav

import io.github.me7aben.knack.engine.Mode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackStackTest {
    private val practice = Screen.Practice("rj45-t568b", Mode.Exam)

    @Test
    fun startsHomeAndNeverPopsBelowIt() {
        val stack = BackStack()
        assertEquals(Screen.Home, stack.current)
        assertFalse(stack.pop())
        assertEquals(1, stack.size)
    }

    @Test
    fun aPracticeIsReplacedByItsResultAndARetryByANewAttempt() {
        val stack = BackStack()
        stack.push(practice)
        val retry = practice.copy(attempt = 1)
        stack.replaceTop(retry)
        assertEquals(retry, stack.current)
        assertEquals(2, stack.size, "a retry does not pile up screens")
        assertTrue(stack.pop())
        assertEquals(Screen.Home, stack.current)
    }

    @Test
    fun resetGoesBackToTheCatalog() {
        val stack = BackStack()
        stack.push(practice)
        stack.push(practice.copy(attempt = 1))
        stack.reset()
        assertEquals(Screen.Home, stack.current)
        assertEquals(1, stack.size)
    }
}
