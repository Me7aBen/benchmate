package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.theme.KnackTheme

/**
 * A real-world checklist: the learner ticks each item after checking it on the bench. Generic: the
 * caller owns [checked] and gets every change through [onCheckedChange]; [marks] (by item id) show
 * the verdict, e.g. a critical item left unchecked.
 */
@Composable
fun Checklist(
    items: List<ChecklistItem>,
    checked: Set<String>,
    onCheckedChange: (id: String, checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    VerdictFeedback(marks)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            ChecklistRow(
                item,
                item.id in checked,
                marks[item.id] ?: Mark.None,
                enabled,
            ) { onCheckedChange(item.id, it) }
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    checked: Boolean,
    mark: Mark,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val feedback = KnackTheme.feedback
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when {
            mark == Mark.Critical -> feedback.criticalContainer
            mark == Mark.Correct -> feedback.correctContainer
            checked -> scheme.secondaryContainer
            else -> scheme.surfaceContainerLow
        },
    )
    val border =
        when (mark) {
            Mark.Correct -> feedback.correct
            Mark.Critical -> feedback.critical
            Mark.None -> scheme.outlineVariant
        }
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark == Mark.Critical) shakeX.shake() }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        border = BorderStroke(if (mark == Mark.None) 1.dp else 2.dp, border),
        modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = shakeX.value }
                .toggleable(value = checked, enabled = enabled, role = Role.Checkbox) { now ->
                    haptic.performHapticFeedback(if (now) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onChange(now)
                },
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors =
                    CheckboxDefaults.colors(
                        checkedColor =
                            if (mark ==
                                Mark.Critical
                            ) {
                                feedback.critical
                            } else {
                                scheme.primary
                            },
                    ),
            )
            Text(item.label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
