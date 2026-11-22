package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalFeedbackColors = staticCompositionLocalOf { LightFeedback }

/** Knack's Material 3 theme plus the feedback colors used by the interactions. */
@Composable
fun KnackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalFeedbackColors provides if (darkTheme) DarkFeedback else LightFeedback) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = KnackTypography,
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
}
