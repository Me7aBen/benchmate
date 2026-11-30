package io.github.me7aben.knack.authoring

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What a model writes when it turns a manual into a practice: a flat, forgiving shape that is easy
 * to describe as a JSON schema. [DraftMapper] turns it into a real [io.github.me7aben.knack.model.Procedure],
 * and the procedure validator has the last word.
 */
@Serializable
data class AuthoringDraft(
    val title: DraftText,
    val summary: DraftText,
    val steps: List<DraftStep>,
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Reads a model's JSON answer; fields the draft does not know are ignored. */
        fun parse(text: String): AuthoringDraft = json.decodeFromString(serializer(), text)
    }
}

/** A text in English and Spanish. */
@Serializable
data class DraftText(
    val en: String,
    val es: String? = null,
)

/** The step types a draft may use: the ones that need no picture. */
object DraftStepType {
    const val ORDER = "order"
    const val CHECKLIST = "checklist"
    const val SET_VALUE = "setValue"
    const val HOLD = "hold"

    val all = listOf(ORDER, CHECKLIST, SET_VALUE, HOLD)
}

/**
 * One step of a draft. Which fields matter depends on [type]:
 * - order: [items] in the correct order (the app shuffles them);
 * - checklist: [items] to check;
 * - setValue: [min], [max], [target], [tolerance] and [unit];
 * - hold: [holdSeconds], how long to keep pressing.
 */
@Serializable
data class DraftStep(
    val type: String,
    val instruction: DraftText,
    val critical: Boolean = false,
    val hint: DraftText? = null,
    val items: List<DraftText> = emptyList(),
    val min: Double? = null,
    val max: Double? = null,
    val target: Double? = null,
    val tolerance: Double? = null,
    val unit: String? = null,
    val holdSeconds: Double? = null,
)
