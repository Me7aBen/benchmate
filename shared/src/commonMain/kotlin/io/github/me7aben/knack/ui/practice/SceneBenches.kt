package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.interaction.HoldGauge
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.kit.CrimperScene
import io.github.me7aben.knack.ui.kit.PlugGeometry
import io.github.me7aben.knack.ui.kit.Rj45PlugScene

/**
 * An order step on the RJ45 plug. Seating the last wire submits the order (pin 1 to pin 8), so
 * the step needs no check button. The marks of the misplaced wires are drawn on the slots where
 * those wires belong, and the hint lights the first slot still to fix.
 */
@Composable
internal fun PlugBench(
    session: PracticeSession,
    step: Step.Order,
    kit: BundledKit,
    language: String,
) {
    val slots = (session.draft as Draft.Slots).itemIds
    val slotMarks =
        session.marks
            .mapNotNull { (id, mark) ->
                step.correctOrder
                    .indexOf(id)
                    .takeIf { it >= 0 }
                    ?.let { it to mark }
            }.toMap()
    Rj45PlugScene(
        wires = StepItems.orderItems(step, Draft.Ordered(step.items.map { it.id }), language, kit.swatchFor),
        slots = slots,
        onSlotsChange = { changed ->
            val draft = Draft.Slots(changed)
            session.edit(draft)
            StepBinding.answerFor(step, draft)?.let { session.submit(step.id, it) }
        },
        modifier = Modifier.fillMaxSize().testTag("step-plug"),
        slotMarks = slotMarks,
        checked = session.showingMistake,
        highlightSlot = if (session.state.hintVisible) PlugGeometry.nextSlotToFix(slots, step.correctOrder) else null,
    )
}

/** A hold step: on the crimper scene when the step asks for it, else on the hold button. */
@Composable
internal fun HoldBench(
    session: PracticeSession,
    step: Step.Hold,
    centered: Modifier,
) {
    val mark = session.marks.values.firstOrNull() ?: Mark.None
    val release: (Float) -> Unit = { session.submit(step.id, StepBinding.released(it)) }
    val window = step.windowStart..step.windowEnd
    if (step.scene == Scenes.CRIMPER) {
        CrimperScene(window, release, Modifier.fillMaxSize().testTag("step-crimper"), mark = mark)
    } else {
        HoldGauge(
            onRelease = release,
            window = window,
            modifier = centered.widthIn(max = 420.dp).testTag("step-hold"),
            fillMillis = step.fillMillis.toInt(),
            mark = mark,
        )
    }
}
