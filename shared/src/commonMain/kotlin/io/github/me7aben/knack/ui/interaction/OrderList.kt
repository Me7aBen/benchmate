package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.order_move_down
import io.github.me7aben.knack.resources.order_move_up
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/** A color chip shown next to an item, e.g. a wire. [stripe] draws a striped wire (white/orange). */
@Immutable
data class Swatch(
    val color: Color,
    val stripe: Color? = null,
)

/** One item the learner puts in order. */
@Immutable
data class OrderItem(
    val id: String,
    val label: String,
    val swatch: Swatch? = null,
)

/**
 * A list the learner reorders by long-pressing an item and dragging it. Generic: it knows nothing
 * about procedures. It reports the new order (item ids, top to bottom) through [onOrderChanged] when
 * the item is dropped, and draws the [marks] the caller computes when checking the answer.
 *
 * Screen readers get "move up" / "move down" actions on every item.
 */
@Composable
fun OrderList(
    items: List<OrderItem>,
    onOrderChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    val order = remember(items) { mutableStateListOf(*items.toTypedArray()) }
    val listState = rememberLazyListState()
    val drag = remember(listState) { ReorderDragState(listState) }
    val currentOnOrderChanged by rememberUpdatedState(onOrderChanged)
    val moveUp = stringResource(Res.string.order_move_up)
    val moveDown = stringResource(Res.string.order_move_down)

    VerdictFeedback(marks)

    fun moveAndReport(
        from: Int,
        to: Int,
    ): Boolean = order.move(from, to).also { moved -> if (moved) currentOnOrderChanged(order.map { it.id }) }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.reorderByDrag(enabled, order, drag) { currentOnOrderChanged(it) },
    ) {
        itemsIndexed(order, key = { _, item -> item.id }) { index, item ->
            val dragging = index == drag.draggingIndex
            val placement =
                if (dragging) {
                    Modifier.zIndex(1f).graphicsLayer { translationY = drag.draggingOffset }
                } else {
                    Modifier.animateItem()
                }
            OrderRow(
                item = item,
                position = index + 1,
                mark = marks[item.id] ?: Mark.None,
                dragging = dragging,
                modifier =
                    placement.semantics {
                        if (enabled) {
                            customActions =
                                listOf(
                                    CustomAccessibilityAction(moveUp) { moveAndReport(index, index - 1) },
                                    CustomAccessibilityAction(moveDown) { moveAndReport(index, index + 1) },
                                )
                        }
                    },
            )
        }
    }
}

private fun MutableList<OrderItem>.move(
    from: Int,
    to: Int,
): Boolean {
    if (from == to || to !in indices) return false
    add(to, removeAt(from))
    return true
}

/** Long-press, drag and drop over the list; reports the new ids order on drop if it changed. */
@Composable
private fun Modifier.reorderByDrag(
    enabled: Boolean,
    order: MutableList<OrderItem>,
    drag: ReorderDragState,
    onDropped: (List<String>) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    val feedback = rememberFeedback()
    return pointerInput(enabled, order) {
        if (!enabled) return@pointerInput
        var idsAtStart = emptyList<String>()
        detectDragGesturesAfterLongPress(
            onDragStart = { pointer ->
                if (drag.start(pointer)) {
                    idsAtStart = order.map { it.id }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            onDrag = { change, amount ->
                change.consume()
                drag.drag(amount.y) { from, to ->
                    if (order.move(from, to)) feedback.play(FeedbackEvent.Tick)
                }
            },
            onDragEnd = {
                drag.end()
                val ids = order.map { it.id }
                if (ids != idsAtStart) onDropped(ids)
            },
            onDragCancel = { drag.end() },
        )
    }
}

@Composable
private fun OrderRow(
    item: OrderItem,
    position: Int,
    mark: Mark,
    dragging: Boolean,
    modifier: Modifier = Modifier,
) {
    val feedback = KnackTheme.feedback
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when {
            mark == Mark.Correct -> feedback.correctContainer
            mark == Mark.Critical -> feedback.criticalContainer
            dragging -> scheme.primaryContainer
            else -> scheme.surfaceContainerLow
        },
    )
    val borderColor by animateColorAsState(
        when (mark) {
            Mark.Correct -> feedback.correct
            Mark.Critical -> feedback.critical
            Mark.None -> if (dragging) scheme.primary else scheme.outlineVariant
        },
    )
    val elevation by animateDpAsState(if (dragging) 8.dp else 0.dp)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark == Mark.Critical) shakeX.shake() }

    Surface(
        modifier = modifier.fillMaxWidth().graphicsLayer { translationX = shakeX.value },
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(if (mark != Mark.None || dragging) 2.dp else 1.dp, borderColor),
        shadowElevation = elevation,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = position.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.width(20.dp),
            )
            item.swatch?.let { SwatchChip(it) }
            Text(item.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            DragHandle(scheme.onSurfaceVariant)
        }
    }
}

private const val STRIPE_SPACING_FRACTION = 0.45f

@Composable
internal fun SwatchChip(swatch: Swatch) {
    val outline = MaterialTheme.colorScheme.outline
    Canvas(Modifier.size(width = 36.dp, height = 22.dp)) {
        val radius = CornerRadius(6.dp.toPx())
        val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }
        clipPath(shape) {
            drawRect(swatch.color)
            swatch.stripe?.let { stripe ->
                val step = size.height * STRIPE_SPACING_FRACTION * 2
                var x = -size.height
                while (x < size.width) {
                    drawLine(
                        color = stripe,
                        start = Offset(x, size.height),
                        end = Offset(x + size.height, 0f),
                        strokeWidth = step / 2,
                    )
                    x += step
                }
            }
        }
        drawRoundRect(outline, cornerRadius = radius, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun DragHandle(color: Color) {
    Canvas(Modifier.size(width = 20.dp, height = 14.dp)) {
        val stroke = 2.dp.toPx()
        for (i in 0..2) {
            val y = stroke / 2 + i * (size.height - stroke) / 2
            drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
        }
    }
}
