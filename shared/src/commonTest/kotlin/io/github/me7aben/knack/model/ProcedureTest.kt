package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProcedureTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun localizedTextFallsBackToEnglish() {
        val text = LocalizedText(en = "Crimp", es = "Ponchar")
        assertEquals("Ponchar", text.forLanguage("es"))
        assertEquals("Crimp", text.forLanguage("en"))
        assertEquals("Crimp", text.forLanguage("fr"))
        assertEquals("Crimp", LocalizedText(en = "Crimp").forLanguage("es"))
    }

    @Test
    fun everyStepTypeSurvivesAJsonRoundTrip() {
        val procedure = Fixtures.procedure()
        val decoded = json.decodeFromString<Procedure>(json.encodeToString(procedure))
        assertEquals(procedure, decoded)
    }

    @Test
    fun stepTypeComesFromTheTypeField() {
        val text =
            """
            {
              "schemaVersion": 1, "id": "p", "title": {"en": "P"}, "summary": {"en": "S"},
              "steps": [
                {"type": "checklist", "id": "c", "instruction": {"en": "Check"}, "critical": true,
                 "items": [{"id": "x", "label": {"en": "X"}}]}
              ]
            }
            """.trimIndent()
        val step = json.decodeFromString<Procedure>(text).steps.single()
        assertIs<Step.Checklist>(step)
        assertEquals(true, step.critical)
    }
}
