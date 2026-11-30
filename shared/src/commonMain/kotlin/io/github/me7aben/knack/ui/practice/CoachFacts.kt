package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.coach.Direction
import io.github.me7aben.knack.coach.MistakeFacts
import io.github.me7aben.knack.model.Step

/**
 * The facts a coach gets about the session's last answer, or null when no mistake panel shows. They
 * come from the engine's check and the package data only, in the learner's [language].
 */
@Composable
internal fun mistakeFactsFor(
    session: PracticeSession,
    step: Step,
    language: String,
): MistakeFacts? {
    val mistakePanel = session.stepFeedback.let { it is StepFeedback.Mistake || it is StepFeedback.Critical }
    val check = session.state.lastCheck?.takeIf { mistakePanel && !it.correct } ?: return null
    val (title, detail) = mistakeLines(step, check, language)
    val placed = placedOrder(session.displayedDraft)
    val wrongSpots =
        (step as? Step.Order)?.let { order ->
            placed?.withIndex()?.filter { (i, id) -> order.correctOrder.getOrNull(i) != id }
        }
    return MistakeFacts(
        procedure = session.procedure.title.forLanguage(language),
        instruction = step.instruction.forLanguage(language),
        critical = step.critical,
        attempt = session.state.currentErrors.coerceAtLeast(1),
        wrongItems =
            wrongSpots?.mapNotNull { (_, id) -> labelOf(step, id, language) }
                ?: wrongNames(step, check.wrongIds, language),
        wrongPlaces =
            wrongSpots
                ?.mapNotNull { (i, id) ->
                    labelOf(step, id, language)?.let { "position ${i + 1}: $it" }
                }.orEmpty(),
        direction = directionOf(step, check.delta),
        explanation = listOfNotNull(title, detail).joinToString(". "),
        reference = step.hint?.forLanguage(language),
        language = language,
    )
}

/** The item ids the learner put in order (tiles or slots), or null for other drafts. */
private fun placedOrder(draft: Draft): List<String?>? =
    when (draft) {
        is Draft.Ordered -> draft.itemIds
        is Draft.Slots -> draft.itemIds
        else -> null
    }

private fun labelOf(
    step: Step,
    id: String?,
    language: String,
): String? =
    (step as? Step.Order)
        ?.items
        ?.firstOrNull { it.id == id }
        ?.label
        ?.forLanguage(language)

/** The names the learner sees for the wrong elements; zones have no name, so their explanation or id. */
private fun wrongNames(
    step: Step,
    wrong: Set<String>,
    language: String,
): List<String> =
    when (step) {
        // In the order they belong, so the coach can start with the first one to fix.
        is Step.Order ->
            step.correctOrder
                .filter { it in wrong }
                .mapNotNull { id ->
                    step.items
                        .firstOrNull { it.id == id }
                        ?.label
                        ?.forLanguage(language)
                }
        is Step.Checklist -> step.items.filter { it.id in wrong }.map { it.label.forLanguage(language) }
        is Step.DragToTarget -> step.pieces.filter { it.id in wrong }.map { it.label.forLanguage(language) }
        is Step.TapZone -> step.zones.filter { it.id in wrong }.map { it.explain?.forLanguage(language) ?: it.id }
        is Step.TapSequence -> step.zones.filter { it.id in wrong }.map { it.explain?.forLanguage(language) ?: it.id }
        is Step.SetValue, is Step.Hold -> emptyList()
    }

private fun directionOf(
    step: Step,
    delta: Double?,
): Direction? =
    when {
        delta == null || delta == 0.0 -> null
        step is Step.SetValue -> if (delta < 0) Direction.ValueTooLow else Direction.ValueTooHigh
        step is Step.Hold -> if (delta < 0) Direction.ReleasedTooEarly else Direction.ReleasedTooLate
        else -> null
    }
