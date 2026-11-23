package io.github.me7aben.knack.ui.interaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.FeedbackColors
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawCheck
import io.github.me7aben.knack.ui.theme.drawShield
import io.github.me7aben.knack.ui.theme.drawWarningTriangle

/** Outline width for a marked element: thicker than the ink, so the verdict reads first. */
internal val MarkWidth = 3.dp

private val BadgeSize = 26.dp

/** How far a badge sticks out past the element's top-end corner, as fractions of its side. */
internal const val BADGE_OVERHANG_X = 0.7f
internal const val BADGE_OVERHANG_Y = 0.3f
private const val CHECK_INSET = 0.2f
private const val CHECK_SIDE = 0.6f
private const val CHECK_STROKE = 0.2f
private const val SHIELD_INSET_X = 0.24f
private const val SHIELD_SIDE = 0.52f

/** The outline color for [mark]; [neutral] when unmarked. */
@Composable
@ReadOnlyComposable
internal fun markColor(
    mark: Mark,
    neutral: Color,
): Color = KnackTheme.feedback.colorFor(mark, neutral)

internal fun FeedbackColors.colorFor(
    mark: Mark,
    neutral: Color,
): Color =
    when (mark) {
        Mark.None -> neutral
        Mark.Correct -> correct
        Mark.Wrong -> mistake
        Mark.Critical -> critical
    }

/**
 * Draws the verdict badge over the top-end corner of the element: a green check, an orange warning
 * triangle for a common mistake, or a filled red badge with a shield for a critical one. Shapes,
 * not only colors, tell them apart.
 */
@Composable
internal fun Modifier.markBadge(mark: Mark): Modifier {
    if (mark == Mark.None) return this
    val feedback = KnackTheme.feedback
    val bench = KnackTheme.bench
    return drawWithContent {
        drawContent()
        val side = BadgeSize.toPx()
        translate(
            size.width - side * BADGE_OVERHANG_X,
            -side * BADGE_OVERHANG_Y,
        ) { drawMarkBadge(mark, side, feedback, bench) }
    }
}

/** A verdict badge of [side] pixels with its top-left corner at the origin. */
internal fun DrawScope.drawMarkBadge(
    mark: Mark,
    side: Float,
    feedback: FeedbackColors,
    bench: BenchColors,
) {
    val center = Offset(side / 2, side / 2)
    val ink = 2.dp.toPx()
    when (mark) {
        Mark.None -> Unit
        Mark.Correct -> {
            drawCircle(bench.ink, side / 2, center)
            drawCircle(feedback.correct, side / 2 - ink, center)
            translate(side * CHECK_INSET, side * CHECK_INSET) {
                drawCheckIn(side * CHECK_SIDE, feedback.onCorrect)
            }
        }
        Mark.Wrong -> drawWarningTriangle(center, side, feedback.mistake, bench.ink)
        Mark.Critical -> {
            drawCircle(bench.ink, side / 2, center)
            drawCircle(feedback.critical, side / 2 - ink, center)
            translate(side * SHIELD_INSET_X, side * CHECK_INSET) {
                drawShieldIn(side * SHIELD_SIDE, feedback.onCritical, feedback.critical)
            }
        }
    }
}

private fun DrawScope.drawCheckIn(
    side: Float,
    color: Color,
) = withSize(side) { drawCheck(color, side * CHECK_STROKE) }

private fun DrawScope.drawShieldIn(
    side: Float,
    color: Color,
    mark: Color,
) = withSize(side) { drawShield(color, mark) }

/** Runs [block] with the draw size set to a [side] x [side] square, then restores it. */
private inline fun DrawScope.withSize(
    side: Float,
    block: DrawScope.() -> Unit,
) {
    val before = drawContext.size
    drawContext.size = Size(side, side)
    block()
    drawContext.size = before
}
