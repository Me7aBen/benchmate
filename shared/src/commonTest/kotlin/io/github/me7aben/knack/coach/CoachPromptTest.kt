package io.github.me7aben.knack.coach

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CoachPromptTest {
    private val facts =
        MistakeFacts(
            procedure = "Measure DC voltage",
            instruction = "Set the dial to 20 V",
            critical = true,
            attempt = 2,
            wrongItems = emptyList(),
            direction = Direction.ValueTooHigh,
            explanation = "Too high",
            language = "es",
        )

    @Test
    fun carriesTheEngineFactsAndTheRules() {
        val prompt = CoachPrompt.build(facts)
        assertTrue("Measure DC voltage" in prompt)
        assertTrue("the value is too high" in prompt)
        assertTrue("in Spanish" in prompt)
        assertTrue("safety" in prompt)
        assertTrue("more than once" in prompt)
    }

    @Test
    fun namesTheWrongElementsWhenThereAreSome() {
        val prompt =
            CoachPrompt.build(
                facts.copy(direction = null, wrongItems = listOf("Red probe"), critical = false, attempt = 1),
            )
        assertTrue("\"Red probe\"" in prompt)
        assertFalse("safety" in prompt)
        assertTrue("in English" in CoachPrompt.build(facts.copy(language = "en")))
    }

    @Test
    fun asksNotToRepeatAndToStartWithTheFirstWrongElement() {
        val prompt = CoachPrompt.build(facts.copy(direction = null, wrongItems = listOf("Blue", "Green")))
        assertTrue("Do NOT repeat" in prompt)
        assertTrue("Start with \"Blue\"" in prompt)
        assertTrue("\"Too high\"" in prompt)
    }

    @Test
    fun givesTheSpotsAndTheAuthorsReferenceAndForbidsOtherFacts() {
        val prompt =
            CoachPrompt.build(
                facts.copy(
                    direction = null,
                    wrongItems = listOf("Blue"),
                    wrongPlaces = listOf("position 1: Blue"),
                    reference = "Orange pair first",
                ),
            )
        assertTrue("position 1: Blue" in prompt)
        assertTrue("Orange pair first" in prompt)
        assertTrue("Use ONLY the facts" in prompt)
    }
}
