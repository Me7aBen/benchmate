package io.github.me7aben.knack.authoring

import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.ProcedureValidator
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.ValidationError
import kotlin.random.Random

/** A draft turned into a procedure, with what the validator found and the steps that were dropped. */
data class AuthoredProcedure(
    val procedure: Procedure,
    val errors: List<ValidationError>,
    /** Instructions of draft steps that could not become a step (unknown type, missing numbers…). */
    val dropped: List<String>,
) {
    /** True when the procedure can be practiced. */
    val valid: Boolean get() = errors.isEmpty()
}

/**
 * Turns an [AuthoringDraft] into a [Procedure]: ids are generated, order items are shuffled (so the
 * answer is not on screen), hold steps get a release window around the asked time, and steps that do
 * not make sense are dropped and reported. Deterministic: the same draft always gives the same procedure.
 */
object DraftMapper {
    /** Hold steps fill the gauge in this many times the asked time; the window is around the asked time. */
    private const val HOLD_FILL_FACTOR = 1.5
    private const val HOLD_WINDOW = 0.08f
    private const val MILLIS = 1000.0
    private const val MIN_ITEMS = 2
    private const val MAX_UNIT_LENGTH = 8
    private const val TENTH = 0.1

    /**
     * Maps [draft]. With the [source] manual, a step whose words are mostly not in the manual is
     * dropped as invented (see [Grounding]).
     */
    fun map(
        draft: AuthoringDraft,
        id: String,
        source: String? = null,
    ): AuthoredProcedure {
        val dropped = mutableListOf<String>()
        // A model that loops writes the same step again; only the first one is kept.
        // An invented step (words not in the manual) is dropped too.
        val seen = mutableSetOf<String>()
        val grounding = source?.let(::Grounding)
        val unique =
            draft.steps.filter { step ->
                val first =
                    seen.add(
                        step.instruction.en
                            .trim()
                            .lowercase(),
                    )
                val grounded = grounding?.covers(step) ?: true
                (first && grounded).also { if (!it) dropped += step.instruction.en }
            }
        val steps =
            unique.mapIndexedNotNull { index, step ->
                toStep(step, "step-${index + 1}").also { if (it == null) dropped += step.instruction.en }
            }
        val procedure =
            Procedure(
                schemaVersion = Procedure.SCHEMA_VERSION,
                id = id,
                title = draft.title.text(),
                summary = draft.summary.text(),
                steps = steps,
            )
        return AuthoredProcedure(procedure, ProcedureValidator.validate(procedure), dropped)
    }

    private fun toStep(
        draft: DraftStep,
        id: String,
    ): Step? {
        val instruction = draft.instruction.text()
        val hint = draft.hint?.text()
        return when (draft.type) {
            DraftStepType.ORDER -> order(draft, id, instruction, hint)
            DraftStepType.CHECKLIST ->
                draft.items.takeIf { it.isNotEmpty() }?.let { items ->
                    Step.Checklist(id, instruction, choices(items, id), hint, draft.critical)
                }
            DraftStepType.SET_VALUE -> value(draft, id, instruction, hint)
            DraftStepType.HOLD -> hold(draft, id, instruction, hint)
            else -> null
        }
    }

    private fun order(
        draft: DraftStep,
        id: String,
        instruction: LocalizedText,
        hint: LocalizedText?,
    ): Step.Order? {
        if (draft.items.size < MIN_ITEMS) return null
        val choices = choices(draft.items, id)
        return Step.Order(
            id = id,
            instruction = instruction,
            items = shuffled(choices, seed = id.hashCode()),
            correctOrder = choices.map { it.id },
            hint = hint,
            critical = draft.critical,
        )
    }

    /**
     * A value step. Models often give only the accepted range ("between 11.5 and 12.5 V") or only a
     * target: the right value is the middle of the range, and when the dial limits are missing the
     * dial runs from 0 to twice the target, so the answer is never at an end of the dial.
     */
    private fun value(
        draft: DraftStep,
        id: String,
        instruction: LocalizedText,
        hint: LocalizedText?,
    ): Step.SetValue? {
        val accepted = acceptedRange(draft) ?: return null
        val target = (accepted.start + accepted.endInclusive) / 2
        val tolerance = (accepted.endInclusive - accepted.start) / 2
        val dialMin = draft.min?.takeIf { it < accepted.start } ?: 0.0
        val dialMax =
            draft.max?.takeIf { it > accepted.endInclusive } ?: (target * 2).coerceAtLeast(accepted.endInclusive + 1)
        return Step.SetValue(
            id = id,
            instruction = instruction,
            min = dialMin.coerceAtMost(accepted.start),
            max = dialMax,
            target = target,
            tolerance = tolerance,
            // An exact value (a dial range, "20 V") needs a dial that clicks, or it cannot be hit.
            step = if (tolerance == 0.0) exactStep(target) else 0.0,
            unit = draft.unit?.trim()?.takeIf(::looksLikeUnit),
            hint = hint,
            critical = draft.critical,
        )
    }

    /** Whole steps for a whole target, else tenths. */
    private fun exactStep(target: Double): Double = if (target % 1.0 == 0.0) 1.0 else TENTH

    /** A unit is a short symbol or word ("V", "N·m", "psi", "mm"); anything longer is model noise. */
    internal fun looksLikeUnit(unit: String): Boolean =
        unit.isNotEmpty() && unit.length <= MAX_UNIT_LENGTH && unit.none { it.isWhitespace() || it == '?' }

    /** The values that count as right: target ± tolerance, or min..max when there is no target. */
    private fun acceptedRange(draft: DraftStep): ClosedFloatingPointRange<Double>? {
        val target = draft.target
        val (min, max) = draft.min to draft.max
        return when {
            target != null -> (draft.tolerance ?: 0.0).coerceAtLeast(0.0).let { (target - it)..(target + it) }
            min != null && max != null && min < max -> min..max
            else -> null
        }
    }

    private fun hold(
        draft: DraftStep,
        id: String,
        instruction: LocalizedText,
        hint: LocalizedText?,
    ): Step.Hold? {
        val seconds = draft.holdSeconds?.takeIf { it > 0 } ?: return null
        val center = (1 / HOLD_FILL_FACTOR).toFloat()
        return Step.Hold(
            id = id,
            instruction = instruction,
            fillMillis = (seconds * HOLD_FILL_FACTOR * MILLIS).toLong(),
            windowStart = center - HOLD_WINDOW,
            windowEnd = center + HOLD_WINDOW,
            hint = hint,
            critical = draft.critical,
        )
    }

    private fun choices(
        items: List<DraftText>,
        stepId: String,
    ): List<Choice> = items.mapIndexed { i, item -> Choice("$stepId-item-${i + 1}", item.text()) }

    /** A shuffle that never leaves the list in its original order (when it has two or more items). */
    internal fun <T> shuffled(
        items: List<T>,
        seed: Int,
    ): List<T> {
        if (items.size < MIN_ITEMS) return items
        val shuffled = items.shuffled(Random(seed))
        return if (shuffled == items) items.drop(1) + items.first() else shuffled
    }

    private fun DraftText.text(): LocalizedText = LocalizedText(en.trim(), es?.trim()?.takeIf { it.isNotEmpty() })
}
