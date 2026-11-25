package io.github.me7aben.knack.model

import kotlin.jvm.JvmName

/** A problem found in a procedure, with the step it belongs to (null for the whole procedure). */
data class ValidationError(
    val stepId: String?,
    val message: String,
)

/**
 * Checks a decoded procedure before the app uses it. Returns every problem found, or an empty list,
 * so an author fixing a package sees all mistakes at once instead of one per run.
 *
 * Rules (see ProcedureValidatorTest):
 * - schemaVersion must be [Procedure.SCHEMA_VERSION]
 * - at least one step; step ids are unique
 * - Order: correctOrder is a permutation of the item ids; a scene must be one of [Scenes.forOrder],
 *   and [Scenes.RJ45_PLUG] needs exactly [Scenes.RJ45_PLUG_SLOTS] items
 * - TapZone: correctZoneIds is not empty and only uses existing zones; a scene must be one of [Scenes.forTapZone]
 * - TapSequence: correctSequence is not empty and only uses existing zones
 * - DragToTarget: every piece is placed, on an existing target; a scene must be one of [Scenes.forDragToTarget]
 * - SetValue: min < max, target inside min..max, tolerance >= 0
 * - SetValue: a scene must be one of [Scenes.forSetValue]
 * - Hold: fillMillis > 0 and 0 <= windowStart < windowEnd <= 1; a scene must be one of [Scenes.forHold]
 * - Checklist: at least one item
 */
object ProcedureValidator {
    fun validate(procedure: Procedure): List<ValidationError> =
        buildList {
            if (procedure.schemaVersion != Procedure.SCHEMA_VERSION) {
                val found = procedure.schemaVersion
                add(
                    ValidationError(
                        null,
                        "schemaVersion $found is not supported (expected ${Procedure.SCHEMA_VERSION})",
                    ),
                )
            }
            if (procedure.steps.isEmpty()) add(ValidationError(null, "the procedure has no steps"))
            val duplicates =
                procedure.steps
                    .groupingBy { it.id }
                    .eachCount()
                    .filterValues { it > 1 }
                    .keys
            if (duplicates.isNotEmpty()) add(ValidationError(null, "duplicate step ids: ${duplicates.joinToString()}"))
            procedure.steps.forEach { step -> stepProblem(step)?.let { add(ValidationError(step.id, it)) } }
        }

    /** The first problem of [step], or null if it is fine. One message per step keeps reports short. */
    private fun stepProblem(step: Step): String? =
        when (step) {
            is Step.Order -> orderProblem(step)
            is Step.TapZone ->
                answersProblem(step.correctZoneIds, step.zones.ids(), "zone")
                    ?: sceneProblem(step.scene, "a tap-zone", Scenes.forTapZone)
            is Step.TapSequence -> answersProblem(step.correctSequence, step.zones.ids(), "zone")
            is Step.DragToTarget ->
                placementProblem(step)
                    ?: sceneProblem(step.scene, "a drag-to-target", Scenes.forDragToTarget)
            is Step.SetValue -> valueProblem(step)
            is Step.Hold -> holdProblem(step)
            is Step.Checklist -> if (step.items.isEmpty()) "the checklist has no items" else null
        }

    private fun orderProblem(step: Step.Order): String? =
        when {
            step.correctOrder.sorted() != step.items.map { it.id }.sorted() ->
                "correctOrder must list every item exactly once"
            step.scene != null && step.scene !in Scenes.forOrder ->
                unknownScene(
                    step.scene,
                    "an order",
                    Scenes.forOrder,
                )
            step.scene == Scenes.RJ45_PLUG && step.items.size != Scenes.RJ45_PLUG_SLOTS ->
                "scene ${Scenes.RJ45_PLUG} needs ${Scenes.RJ45_PLUG_SLOTS} items, found ${step.items.size}"
            else -> null
        }

    private fun sceneProblem(
        scene: String?,
        stepKind: String,
        known: Set<String>,
    ): String? = if (scene != null && scene !in known) unknownScene(scene, stepKind, known) else null

    private fun unknownScene(
        scene: String,
        stepKind: String,
        known: Set<String>,
    ) = "unknown scene for $stepKind step: $scene (known: ${known.joinToString()})"

    private fun answersProblem(
        answers: Collection<String>,
        known: Set<String>,
        what: String,
    ): String? {
        val unknown = answers.filterNot { it in known }
        return when {
            answers.isEmpty() -> "there is no correct $what"
            unknown.isNotEmpty() -> "unknown $what ids: ${unknown.joinToString()}"
            else -> null
        }
    }

    private fun placementProblem(step: Step.DragToTarget): String? {
        val unplaced = step.pieces.ids() - step.placement.keys
        val unknownPieces = step.placement.keys - step.pieces.ids()
        val unknownTargets = step.placement.values.toSet() - step.targets.ids()
        return when {
            unplaced.isNotEmpty() -> "pieces without a target: ${unplaced.joinToString()}"
            unknownPieces.isNotEmpty() -> "unknown piece ids: ${unknownPieces.joinToString()}"
            unknownTargets.isNotEmpty() -> "unknown target ids: ${unknownTargets.joinToString()}"
            else -> null
        }
    }

    private fun valueProblem(step: Step.SetValue): String? =
        when {
            step.min >= step.max -> "min must be lower than max"
            step.target !in step.min..step.max -> "target ${step.target} is outside ${step.min}..${step.max}"
            step.tolerance < 0 -> "tolerance cannot be negative"
            else -> sceneProblem(step.scene, "a set-value", Scenes.forSetValue)
        }

    private fun holdProblem(step: Step.Hold): String? =
        when {
            step.fillMillis <= 0 -> "fillMillis must be positive"
            step.windowStart < 0f || step.windowEnd > 1f -> "the release window must be inside 0..1"
            step.windowStart >= step.windowEnd -> "windowStart must be lower than windowEnd"
            step.scene != null && step.scene !in Scenes.forHold -> unknownScene(step.scene, "a hold", Scenes.forHold)
            else -> null
        }

    @JvmName("choiceIds")
    private fun List<Choice>.ids(): Set<String> = mapTo(mutableSetOf()) { it.id }

    @JvmName("zoneIds")
    private fun List<Zone>.ids(): Set<String> = mapTo(mutableSetOf()) { it.id }
}
