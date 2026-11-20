package io.github.me7aben.knack.ui.interaction

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/** [Single]: every tap is an answer. [Sequence]: taps build a path that is drawn on the image. */
enum class TapMode { Single, Sequence }

/**
 * A tappable area of an image, in normalized coordinates: (0, 0) is the top-left corner of the image
 * and (1, 1) the bottom-right one, so zones do not depend on the image resolution.
 */
@Immutable
data class TapZone(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    init {
        require(left in 0f..1f && right in 0f..1f && top in 0f..1f && bottom in 0f..1f) {
            "Zone $id must use normalized coordinates (0..1)"
        }
        require(left < right && top < bottom) { "Zone $id has no area" }
    }

    /** The zone in pixels for an image drawn at [size]. */
    fun toRect(size: Size): Rect = Rect(left * size.width, top * size.height, right * size.width, bottom * size.height)
}

/**
 * Finds the zone hit by a tap at [point] on an image drawn at [size]. Zones smaller than [minTouch]
 * pixels are enlarged around their center so they stay easy to hit with a finger; when enlarged zones
 * overlap, the one whose center is closest to the tap wins.
 */
internal fun hitTest(
    zones: List<TapZone>,
    point: Offset,
    size: Size,
    minTouch: Float,
): TapZone? =
    zones
        .map { it to it.toRect(size).atLeast(minTouch) }
        .filter { (_, rect) -> rect.contains(point) }
        .minByOrNull { (_, rect) -> (rect.center - point).getDistanceSquared() }
        ?.first

private fun Rect.atLeast(min: Float): Rect {
    val halfWidth = maxOf(width, min) / 2
    val halfHeight = maxOf(height, min) / 2
    return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
}
