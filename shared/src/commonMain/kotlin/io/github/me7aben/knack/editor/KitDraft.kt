package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.PackageLoader
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.ValidationError

/** What the editor knows about the text being written: a kit ready to save, or what to fix. */
sealed interface DraftCheck {
    data class Ready(
        val procedure: Procedure,
    ) : DraftCheck

    data class Problems(
        val errors: List<ValidationError>,
    ) : DraftCheck
}

/**
 * The teacher's kit as text (`procedure.json`), checked with the same [PackageLoader] the phones
 * use, so a kit the editor accepts is a kit every phone can open. Kits made here carry no images.
 */
object KitDraft {
    fun check(json: String): DraftCheck =
        when (val result = PackageLoader.load(json, files = emptySet())) {
            is LoadResult.Loaded -> DraftCheck.Ready(result.procedure)
            is LoadResult.Invalid -> DraftCheck.Problems(result.errors)
        }

    /** A small kit to start from: one step of each common kind, in English and Spanish. */
    val template: String =
        """
        {
          "schemaVersion": 1,
          "id": "my-new-kit",
          "title": { "en": "My new kit", "es": "Mi nuevo kit" },
          "summary": { "en": "What the learner practices.", "es": "Lo que se practica." },
          "steps": [
            {
              "type": "checklist",
              "id": "prepare",
              "instruction": { "en": "Get ready", "es": "Prepárate" },
              "items": [
                { "id": "tools", "label": { "en": "Tools on the bench", "es": "Herramientas en la mesa" } },
                { "id": "power", "label": { "en": "Power off", "es": "Energía apagada" } }
              ]
            },
            {
              "type": "order",
              "id": "sequence",
              "instruction": { "en": "Put the steps in order", "es": "Ordena los pasos" },
              "hint": { "en": "Measure before you cut.", "es": "Mide antes de cortar." },
              "items": [
                { "id": "measure", "label": { "en": "Measure", "es": "Medir" } },
                { "id": "mark", "label": { "en": "Mark", "es": "Marcar" } },
                { "id": "cut", "label": { "en": "Cut", "es": "Cortar" } }
              ],
              "correctOrder": ["measure", "mark", "cut"]
            },
            {
              "type": "setValue",
              "id": "voltage",
              "instruction": { "en": "Set the supply to 12 V", "es": "Ajusta la fuente a 12 V" },
              "critical": true,
              "min": 0, "max": 24, "target": 12, "tolerance": 0.5, "step": 0.5, "unit": "V"
            }
          ]
        }
        """.trimIndent()
}
