package io.github.me7aben.knack.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// "The bench is the interface": every screen is a cutting mat seen from above. Objects are drawn
// with a thick ink outline, brass marks what can be touched or where something goes, and paper is
// for labels and cards. Feedback colors live apart from the Material roles (see FeedbackColors).

/** The colors of the bench itself, which Material 3 has no slots for. */
@Immutable
data class BenchColors(
    /** The cutting mat behind every screen. */
    val mat: Color,
    /** Fine grid lines on the mat. */
    val grid: Color,
    /** The stronger grid line every 80 dp. */
    val gridMajor: Color,
    /** Ruler ticks along the top edge. */
    val ruler: Color,
    /** The outline of every drawn object. */
    val ink: Color,
    /** Drop targets, highlights and the hint button. */
    val brass: Color,
    /** The main button. */
    val brassButton: Color,
    /** The darker lip under the main button. */
    val brassShadow: Color,
    /** Brass-colored text on paper, dark enough to read. */
    val brassText: Color,
    /** Text and icons on brass. */
    val onBrass: Color,
    /** Cards, tickets and labels. */
    val paper: Color,
    /** Text on paper. */
    val onPaper: Color,
    /** Secondary text on paper. */
    val onPaperMuted: Color,
    /** Dark panels laid on the mat. */
    val panel: Color,
    /** A see-through card laid on the mat, and its thin outline. */
    val card: Color,
    val cardLine: Color,
    /** The outline of a secondary button on the mat. */
    val ghostLine: Color,
    /** Titles on the mat. */
    val title: Color,
    /** Help text under titles on the mat. */
    val help: Color,
    /** Longer text to read on the mat, a little softer than titles. */
    val reading: Color,
    /** A plastic body, e.g. a connector. */
    val plastic: Color,
    /** Metal contacts. */
    val contact: Color,
)

internal val SlateBench =
    BenchColors(
        mat = Color(0xFF3E4A47),
        grid = Color(0x0FFFFFFF),
        gridMajor = Color(0x1FFFFFFF),
        ruler = Color(0x66C9D3D0),
        ink = Color(0xFF1E2327),
        brass = Color(0xFFE0A93A),
        brassButton = Color(0xFFF0B03C),
        brassShadow = Color(0xFFC98A1E),
        brassText = Color(0xFF8A5A14),
        onBrass = Color(0xFF1E2327),
        paper = Color(0xFFFFFDF6),
        onPaper = Color(0xFF1E2327),
        onPaperMuted = Color(0xFF41484D),
        panel = Color(0xFF2E3735),
        card = Color(0x47000000),
        cardLine = Color(0x24FFFFFF),
        ghostLine = Color(0x8CFFFFFF),
        title = Color(0xFFFFFFFF),
        help = Color(0xFFC9D3D0),
        reading = Color(0xFFE6ECEA),
        plastic = Color(0xFFE8EEF0),
        contact = Color(0xFFF5C542),
    )

/** The warm, light mat: same objects, paper-colored bench. */
internal val LightBench =
    SlateBench.copy(
        mat = Color(0xFFE6E0D2),
        grid = Color(0x141E2327),
        gridMajor = Color(0x241E2327),
        ruler = Color(0x991E2327),
        panel = Color(0xFFF4F0E4),
        card = Color(0x141E2327),
        cardLine = Color(0x241E2327),
        ghostLine = Color(0x8C1E2327),
        title = Color(0xFF1E2327),
        help = Color(0xFF4A5452),
        reading = Color(0xFF2A3230),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = SlateBench.brassButton,
        onPrimary = SlateBench.onBrass,
        primaryContainer = Color(0xFF5C4614),
        onPrimaryContainer = Color(0xFFFFE2AE),
        secondary = SlateBench.help,
        onSecondary = SlateBench.ink,
        secondaryContainer = Color(0xFF4A5754),
        onSecondaryContainer = Color(0xFFE4ECE9),
        tertiary = SlateBench.brass,
        onTertiary = SlateBench.onBrass,
        tertiaryContainer = Color(0xFF5C4614),
        onTertiaryContainer = Color(0xFFFFE2AE),
        error = Color(0xFFFF8A65),
        onError = SlateBench.ink,
        background = SlateBench.mat,
        onBackground = SlateBench.title,
        surface = SlateBench.mat,
        onSurface = Color(0xFFF4F6F5),
        surfaceVariant = Color(0xFF4A5754),
        onSurfaceVariant = SlateBench.help,
        surfaceContainerLowest = Color(0xFF29312F),
        surfaceContainerLow = SlateBench.panel,
        surfaceContainer = Color(0xFF343E3B),
        surfaceContainerHigh = Color(0xFF3A4542),
        surfaceContainerHighest = Color(0xFF465350),
        outline = Color(0xFF8A9894),
        outlineVariant = Color(0xFF5A6764),
    )

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = SlateBench.brassButton,
        onPrimary = SlateBench.onBrass,
        primaryContainer = Color(0xFFFFE2AE),
        onPrimaryContainer = Color(0xFF3A2A00),
        secondary = Color(0xFF4A5452),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDCE3E0),
        onSecondaryContainer = SlateBench.ink,
        tertiary = Color(0xFF8A5A14),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDDB3),
        onTertiaryContainer = Color(0xFF2C1700),
        error = Color(0xFFD9541E),
        onError = Color(0xFFFFFFFF),
        background = LightBench.mat,
        onBackground = SlateBench.ink,
        surface = LightBench.mat,
        onSurface = SlateBench.ink,
        surfaceVariant = Color(0xFFD6D0C2),
        onSurfaceVariant = LightBench.help,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = LightBench.panel,
        surfaceContainer = Color(0xFFEDE8DC),
        surfaceContainerHigh = Color(0xFFE2DCCE),
        surfaceContainerHighest = Color(0xFFD8D1C2),
        outline = Color(0xFF6E7774),
        outlineVariant = Color(0xFFB9B3A6),
    )

/**
 * Colors for practice feedback. `correct` confirms a right answer. `mistake` outlines a common
 * mistake (never a fill, and always with a triangle, so it does not rely on color alone).
 * `critical` is the filled badge with a shield for a mistake on a safety-critical step.
 */
@Immutable
data class FeedbackColors(
    val correct: Color,
    val onCorrect: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val mistake: Color,
    val onMistake: Color,
    val critical: Color,
    val onCritical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
)

internal val SlateFeedback =
    FeedbackColors(
        correct = Color(0xFF3FA35B),
        onCorrect = Color(0xFFFFFFFF),
        correctContainer = Color(0xFF2F4A3A),
        onCorrectContainer = Color(0xFFD5F2DD),
        mistake = Color(0xFFFF8A65),
        onMistake = Color(0xFF1E2327),
        critical = Color(0xFFC62828),
        onCritical = Color(0xFFFFFFFF),
        criticalContainer = Color(0xFF5A2424),
        onCriticalContainer = Color(0xFFFFDAD5),
    )

internal val LightFeedback =
    SlateFeedback.copy(
        correct = Color(0xFF2E8B4A),
        correctContainer = Color(0xFFD5F2DD),
        onCorrectContainer = Color(0xFF00210F),
        mistake = Color(0xFFE0612F),
        criticalContainer = Color(0xFFFFDAD5),
        onCriticalContainer = Color(0xFF410001),
    )
