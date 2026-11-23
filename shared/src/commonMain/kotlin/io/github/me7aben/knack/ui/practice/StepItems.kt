package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.Zone
import io.github.me7aben.knack.ui.interaction.ChecklistItem
import io.github.me7aben.knack.ui.interaction.DragPiece
import io.github.me7aben.knack.ui.interaction.DropTarget
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.Swatch
import io.github.me7aben.knack.ui.interaction.TapZone

/** What the interaction components show for a step, in the learner's [language] ("en" or "es"). Pure. */
object StepItems {
    /** The tiles of an order step; [swatchFor] gives a color chip for known items (e.g. wires). */
    fun orderItems(
        step: Step.Order,
        draft: Draft.Ordered,
        language: String,
        swatchFor: (String) -> Swatch? = { null },
    ): List<OrderItem> {
        val byId = step.items.associateBy { it.id }
        return draft.itemIds.mapNotNull { id ->
            byId[id]?.let { OrderItem(id, it.label.forLanguage(language), swatchFor(id)) }
        }
    }

    fun checklistItems(
        step: Step.Checklist,
        language: String,
    ): List<ChecklistItem> = step.items.map { ChecklistItem(it.id, it.label.forLanguage(language)) }

    fun tapZones(zones: List<Zone>): List<TapZone> = zones.map { TapZone(it.id, it.left, it.top, it.right, it.bottom) }

    fun dragPieces(
        step: Step.DragToTarget,
        language: String,
    ): List<DragPiece> = step.pieces.map { DragPiece(it.id, it.label.forLanguage(language)) }

    fun dropTargets(
        step: Step.DragToTarget,
        language: String,
    ): List<DropTarget> = step.targets.map { DropTarget(it.id, it.label.forLanguage(language)) }
}
