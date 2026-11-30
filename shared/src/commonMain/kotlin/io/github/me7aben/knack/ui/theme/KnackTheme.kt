package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LocalFeedbackColors = staticCompositionLocalOf { LightFeedback }
private val LocalBenchColors = staticCompositionLocalOf { LightBench }
private val LocalBenchType = staticCompositionLocalOf<BenchType> { error("KnackTheme is missing") }

private val BenchShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(Bench.PaperRadius),
        large = RoundedCornerShape(Bench.CardRadius),
        extraLarge = RoundedCornerShape(14.dp),
    )

/**
 * Benchmate's theme: Material 3 on top of the field bench. [darkTheme] picks the pine night bench;
 * the default is the light field notebook, which reads in sunlight.
 */
@Composable
fun KnackTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val type = benchType()
    CompositionLocalProvider(
        LocalBenchType provides type,
        LocalFeedbackColors provides if (darkTheme) SlateFeedback else LightFeedback,
        LocalBenchColors provides if (darkTheme) SlateBench else LightBench,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = type.toMaterial(),
            shapes = BenchShapes,
            content = content,
        )
    }
}

/** Access to theme values that Material 3 has no slot for. */
object KnackTheme {
    val feedback: FeedbackColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFeedbackColors.current

    val bench: BenchColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBenchColors.current

    /** The text roles; the only place text sizes come from. */
    val type: BenchType
        @Composable
        @ReadOnlyComposable
        get() = LocalBenchType.current
}
