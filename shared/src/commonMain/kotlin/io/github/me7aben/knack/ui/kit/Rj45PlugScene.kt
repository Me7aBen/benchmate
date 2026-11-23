package io.github.me7aben.knack.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.plug_cable_print
import io.github.me7aben.knack.resources.plug_pin_empty
import io.github.me7aben.knack.resources.plug_pin_state
import io.github.me7aben.knack.resources.plug_place
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.VerdictFeedback
import io.github.me7aben.knack.ui.interaction.isMistake
import io.github.me7aben.knack.ui.interaction.shake
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.kit.PlugGeometry as G

/** A wire being dragged: which one, where its tip is (design units) and the slot it came from. */
private data class WireDrag(
    val wire: String,
    val tip: Offset,
    val fromSlot: Int?,
)

/**
 * The RJ45 plug seen from above: drag each loose wire's tip into a slot, pin 1 on the left. A drop
 * near a slot snaps into it; a seated wire can be dragged to another slot (the wires swap) or out
 * again. [slots] holds the wire id in each slot (null = empty) and every change goes to
 * [onSlotsChange]; the caller decides when the order is checked.
 *
 * After a check, [slotMarks] marks slots (orange outline and a "!" triangle for a common mistake)
 * and [checked] draws a tick on the other seated slots. [highlightSlot] is the slot a hint points at.
 * [wires] gives the label and colors of each wire, in the order they wait on the fan.
 */
@Composable
fun Rj45PlugScene(
    wires: List<OrderItem>,
    slots: List<String?>,
    onSlotsChange: (List<String?>) -> Unit,
    modifier: Modifier = Modifier,
    slotMarks: Map<Int, Mark> = emptyMap(),
    checked: Boolean = false,
    highlightSlot: Int? = null,
    enabled: Boolean = true,
) {
    val dragging = remember { mutableStateOf<WireDrag?>(null) }
    val feedback = rememberFeedback()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(slotMarks) { if (slotMarks.values.any { it.isMistake }) shakeX.shake() }
    VerdictFeedback(slotMarks.mapKeys { (slot, _) -> "slot-$slot" })

    val byId = wires.associateBy { it.id }
    val looseTips =
        wires
            .mapIndexed { i, wire -> wire.id to G.fanTip(i, wires.size) }
            .filter { (id, _) -> id !in slots && id != dragging.value?.wire }
            .toMap()
    val seat: (List<String?>) -> Unit = {
        onSlotsChange(it)
        feedback.play(FeedbackEvent.Tick)
    }
    val text = rememberTextMeasurer()
    val correct = KnackTheme.feedback.correct
    val description = sceneDescription(slots, byId)
    val actions = placeActions(wires, slots, seat)
    val print = stringResource(Res.string.plug_cable_print)

    Canvas(
        modifier
            .semantics {
                contentDescription = description
                customActions = actions
            }.wireDragging(enabled, slots, looseTips, dragging, onTakeOut = onSlotsChange, onSeat = seat),
    ) {
        val (scale, offset) = G.fit(size)
        val dragged = dragging.value
        withTransform({
            translate(offset.x, offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            slots.forEachIndexed { i, id ->
                val wire = id?.let(byId::get)
                if (wire != null && id != dragged?.wire) drawWire(G.slotEntry(i), wire, lifted = false, seated = true)
            }
            drawPlug(
                PlugLook(slots, byId, dragged?.wire, slotMarks, checked, highlightSlot, shakeX.value, correct),
                text,
            )
            looseTips.forEach { (id, tip) -> byId[id]?.let { drawWire(tip, it, lifted = false, seated = false) } }
            dragged?.let { d -> byId[d.wire]?.let { drawWire(d.tip, it, lifted = true, seated = false) } }
            drawJacket(text, print)
        }
    }
}

/**
 * Picks up a loose tip or a seated wire where the finger (or mouse) goes down, follows it, and on
 * release seats it in the slot under it ([onSeat]) or, for a wire taken out of a slot and dropped
 * away from the plug, takes it out ([onTakeOut]).
 */
@Composable
private fun Modifier.wireDragging(
    enabled: Boolean,
    slots: List<String?>,
    looseTips: Map<String, Offset>,
    dragging: MutableState<WireDrag?>,
    onTakeOut: (List<String?>) -> Unit,
    onSeat: (List<String?>) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    val currentSlots by rememberUpdatedState(slots)
    val currentTips by rememberUpdatedState(looseTips)
    val currentTakeOut by rememberUpdatedState(onTakeOut)
    val currentSeat by rememberUpdatedState(onSeat)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown()
            val (scale, offset) = G.fit(size.toSize())
            val point = (down.position - offset) / scale
            val seated = G.seatedSlotAt(point, currentSlots)
            val loose = G.tipAt(point, currentTips)
            val wire = loose ?: seated?.let { currentSlots[it] } ?: return@awaitEachGesture
            down.consume()
            var current = WireDrag(wire, point, if (loose == null) seated else null)
            dragging.value = current
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            drag(down.id) { change ->
                current = current.copy(tip = current.tip + change.positionChange() / scale)
                dragging.value = current
                change.consume()
            }
            dragging.value = null
            val slot = G.dropSlotAt(current.tip)
            when {
                slot != null -> currentSeat(G.place(currentSlots, current.wire, slot))
                current.fromSlot != null -> currentTakeOut(G.remove(currentSlots, current.wire))
            }
        }
    }
}

@Composable
private fun sceneDescription(
    slots: List<String?>,
    byId: Map<String, OrderItem>,
): String {
    val empty = stringResource(Res.string.plug_pin_empty)
    return slots
        .mapIndexed { i, id -> stringResource(Res.string.plug_pin_state, i + 1, id?.let { byId[it]?.label } ?: empty) }
        .joinToString(". ")
}

/**
 * Screen-reader actions: put the first loose wire on any pin. Each action moves one wire, so a
 * screen-reader user seats all eight in order without dragging.
 */
@Composable
private fun placeActions(
    wires: List<OrderItem>,
    slots: List<String?>,
    onChange: (List<String?>) -> Unit,
): List<CustomAccessibilityAction> {
    val next = wires.firstOrNull { it.id !in slots } ?: return emptyList()
    return (0 until G.SLOTS).map { slot ->
        CustomAccessibilityAction(stringResource(Res.string.plug_place, next.label, slot + 1)) {
            onChange(G.place(slots, next.id, slot))
            true
        }
    }
}

internal fun IntSize.toSize() = Size(width.toFloat(), height.toFloat())
