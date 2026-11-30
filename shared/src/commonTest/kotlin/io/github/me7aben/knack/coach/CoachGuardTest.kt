package io.github.me7aben.knack.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoachGuardTest {
    private val swapped =
        MistakeFacts(
            procedure = "Crimp an RJ45 cable",
            instruction = "Put the wires in T568B order",
            critical = false,
            attempt = 1,
            wrongItems = listOf("Blue", "Green"),
            explanation = "Positions 4 and 6 are swapped",
            language = "en",
        )

    @Test
    fun keepsAHintThatNamesAWrongElement() {
        assertEquals(
            "Look again at the blue wire.",
            CoachGuard.accept(swapped, "  \"Look again at the **blue** wire.\" "),
        )
    }

    @Test
    fun dropsAHintAboutSomethingTheEngineDidNotFind() {
        assertNull(CoachGuard.accept(swapped, "Your brown pair is split; keep brown and brown-white together."))
    }

    @Test
    fun dropsEmptyAndLongHints() {
        assertNull(CoachGuard.accept(swapped, "   "))
        assertNull(CoachGuard.accept(swapped, "blue " + "word ".repeat(CoachGuard.MAX_WORDS)))
    }

    @Test
    fun matchesNamesWithoutAccentsOrCase() {
        val facts = swapped.copy(wrongItems = listOf("Verde/blanco"), language = "es")
        assertEquals("Revisa el VERDE.", CoachGuard.accept(facts, "Revisa el VERDE."))
        val accented = swapped.copy(wrongItems = listOf("Interruptor térmico"), language = "es")
        assertEquals("Mira el termico otra vez.", CoachGuard.accept(accented, "Mira el termico otra vez."))
    }

    @Test
    fun aValueHintMustNotPointTheOppositeWay() {
        val low = swapped.copy(wrongItems = emptyList(), direction = Direction.ValueTooLow)
        assertEquals("Turn it a bit higher.", CoachGuard.accept(low, "Turn it a bit higher."))
        assertNull(CoachGuard.accept(low, "Bring the dial down a little."))
        val high = low.copy(direction = Direction.ValueTooHigh)
        assertNull(CoachGuard.accept(high, "Turn it a bit higher."))
        assertEquals("Reduce it slightly.", CoachGuard.accept(high, "Reduce it slightly."))
        val reference = "Think of about two finger widths."
        assertEquals(reference, CoachGuard.accept(low, reference))
    }

    @Test
    fun spanishDirectionWordsWork() {
        val early = swapped.copy(wrongItems = emptyList(), direction = Direction.ReleasedTooEarly, language = "es")
        assertEquals("Mantén presionado un poco más.", CoachGuard.accept(early, "Mantén presionado un poco más."))
        assertNull(CoachGuard.accept(early, "Suéltalo antes."))
    }

    @Test
    fun dropsAHintThatCopiesWhatThePanelAlreadySays() {
        val facts =
            swapped.copy(
                explanation = "El azul va en el pin 4, en el centro.",
                language = "es",
                wrongItems = listOf("Azul"),
            )
        assertNull(CoachGuard.accept(facts, "Recuerda: el Azul va en el pin 4, en el centro, y revisa el resto."))
        assertEquals(
            "Busca el par azul: siempre queda partido por el centro.",
            CoachGuard.accept(facts, "Busca el par azul: siempre queda partido por el centro."),
        )
    }

    @Test
    fun dropsAHintThatCallsSomethingCorrect() {
        val facts = swapped.copy(wrongItems = listOf("Blanco / naranja"), language = "es")
        assertNull(CoachGuard.accept(facts, "Blanco / naranja es correcto. Revisa los demás."))
        assertNull(CoachGuard.accept(swapped, "Well done on the blue wire, now check green."))
    }
}
