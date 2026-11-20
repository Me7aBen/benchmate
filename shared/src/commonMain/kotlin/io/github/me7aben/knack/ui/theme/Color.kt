package io.github.me7aben.knack.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Workshop palette: steel blue for actions, slate for structure, brass for highlights,
// graphite surfaces. Feedback colors live apart from the Material roles (see FeedbackColors).

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF2B5F7F),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFE4F2),
        onPrimaryContainer = Color(0xFF0B2A3D),
        secondary = Color(0xFF5E6B73),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDCE4E9),
        onSecondaryContainer = Color(0xFF1A2429),
        tertiary = Color(0xFF8A5A14),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDDB3),
        onTertiaryContainer = Color(0xFF2C1700),
        background = Color(0xFFF6F7F8),
        onBackground = Color(0xFF1B1D1F),
        surface = Color(0xFFF6F7F8),
        onSurface = Color(0xFF1B1D1F),
        surfaceVariant = Color(0xFFDDE3E8),
        onSurfaceVariant = Color(0xFF41484D),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F2F4),
        surfaceContainer = Color(0xFFEAECEE),
        surfaceContainerHigh = Color(0xFFE4E6E9),
        surfaceContainerHighest = Color(0xFFDEE1E3),
        outline = Color(0xFF71787E),
        outlineVariant = Color(0xFFC1C7CD),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF97CBEE),
        onPrimary = Color(0xFF003349),
        primaryContainer = Color(0xFF124A66),
        onPrimaryContainer = Color(0xFFCFE4F2),
        secondary = Color(0xFFBFC8CE),
        onSecondary = Color(0xFF29333A),
        secondaryContainer = Color(0xFF3F4A51),
        onSecondaryContainer = Color(0xFFDCE4E9),
        tertiary = Color(0xFFF0BE73),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF6A4300),
        onTertiaryContainer = Color(0xFFFFDDB3),
        background = Color(0xFF121416),
        onBackground = Color(0xFFE2E3E5),
        surface = Color(0xFF121416),
        onSurface = Color(0xFFE2E3E5),
        surfaceVariant = Color(0xFF41484D),
        onSurfaceVariant = Color(0xFFC1C7CD),
        surfaceContainerLowest = Color(0xFF0D0F11),
        surfaceContainerLow = Color(0xFF1A1C1E),
        surfaceContainer = Color(0xFF1E2022),
        surfaceContainerHigh = Color(0xFF282A2D),
        surfaceContainerHighest = Color(0xFF333538),
        outline = Color(0xFF8B9297),
        outlineVariant = Color(0xFF41484D),
    )

/**
 * Colors for practice feedback. `correct` confirms a right answer; `critical` marks a mistake on a
 * safety-critical step, which is stronger than a normal error.
 */
@Immutable
data class FeedbackColors(
    val correct: Color,
    val onCorrect: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val critical: Color,
    val onCritical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
)

internal val LightFeedback =
    FeedbackColors(
        correct = Color(0xFF1E7A46),
        onCorrect = Color(0xFFFFFFFF),
        correctContainer = Color(0xFFC6EFD3),
        onCorrectContainer = Color(0xFF00210F),
        critical = Color(0xFFC62828),
        onCritical = Color(0xFFFFFFFF),
        criticalContainer = Color(0xFFFFDAD5),
        onCriticalContainer = Color(0xFF410001),
    )

internal val DarkFeedback =
    FeedbackColors(
        correct = Color(0xFF7FD9A0),
        onCorrect = Color(0xFF00391C),
        correctContainer = Color(0xFF00522B),
        onCorrectContainer = Color(0xFFC6EFD3),
        critical = Color(0xFFFFB4A6),
        onCritical = Color(0xFF690100),
        criticalContainer = Color(0xFF93000A),
        onCriticalContainer = Color(0xFFFFDAD5),
    )
