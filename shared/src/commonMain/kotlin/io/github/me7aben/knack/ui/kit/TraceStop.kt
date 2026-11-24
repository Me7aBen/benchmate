package io.github.me7aben.knack.ui.kit

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource

/**
 * One stop of the current's path: the tap zone it answers, its name, its color in the legend, and
 * where its number badge goes from the zone's center (design units), so badges never sit on each other.
 */
@Immutable
data class TraceStop(
    val zoneId: String,
    val label: StringResource,
    val color: Color,
    val badgeOffset: Offset,
)
