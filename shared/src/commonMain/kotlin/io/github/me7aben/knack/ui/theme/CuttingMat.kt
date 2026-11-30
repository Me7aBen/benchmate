package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

private val Dot = 1.2.dp
private val MajorDot = 2.dp

/**
 * Draws the field notebook behind the content: the page color and a dot every 20 dp, a stronger
 * one every 100 dp. (The name is kept from the cutting mat it replaced, so callers stay the same.)
 */
fun Modifier.cuttingMat(colors: BenchColors): Modifier =
    drawBehind {
        drawRect(colors.mat)
        val minor = Bench.GridMinor.toPx()
        val dot = Dot.toPx()
        val majorDot = MajorDot.toPx()
        var x = 1
        while (x * minor < size.width) {
            var y = 1
            while (y * minor < size.height) {
                val major = x % Bench.GRID_MAJOR_EVERY == 0 && y % Bench.GRID_MAJOR_EVERY == 0
                drawCircle(
                    if (major) colors.gridMajor else colors.grid,
                    if (major) majorDot else dot,
                    Offset(x * minor, y * minor),
                )
                y++
            }
            x++
        }
    }

/** Start padding of a screen on the mat. */
val ScreenStart = Bench.Gutter

/** A screen laid on the field notebook. */
@Composable
fun CuttingMat(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.cuttingMat(KnackTheme.bench)) {
        CompositionLocalProvider(LocalContentColor provides KnackTheme.bench.title) { content() }
    }
}
