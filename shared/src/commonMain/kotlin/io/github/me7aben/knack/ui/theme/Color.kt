package io.github.me7aben.knack.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// The field bench: every screen is a page of a field notebook, dotted and lit by daylight. Objects
// have a thin pine outline, cobalt (still called brass in code) marks what can be touched or where
// something goes, and white paper is for labels and cards. Feedback colors live apart from the
// Material roles (see FeedbackColors).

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

/** The night variant of the field bench: deep pine, for dark rooms. */
internal val SlateBench =
    BenchColors(
        mat = Color(0xFF10241F),
        grid = Color(0x1FFFFFFF),
        gridMajor = Color(0x33FFFFFF),
        ruler = Color(0x00000000),
        ink = Color(0xFF0B1F1A),
        brass = Color(0xFF8FA8FF),
        brassButton = Color(0xFF9DB3FF),
        brassShadow = Color(0xFF6F8BF0),
        brassText = Color(0xFF1F44B8),
        onBrass = Color(0xFF0B1F1A),
        paper = Color(0xFFFFFFFF),
        onPaper = Color(0xFF10302A),
        onPaperMuted = Color(0xFF3E5A53),
        panel = Color(0xFF0B1B17),
        card = Color(0x33000000),
        cardLine = Color(0x29FFFFFF),
        ghostLine = Color(0x99FFFFFF),
        title = Color(0xFFFFFFFF),
        help = Color(0xFFBFD3CC),
        reading = Color(0xFFE3EEEA),
        plastic = Color(0xFFE8EEF0),
        contact = Color(0xFFF5C542),
    )

/**
 * The field bench, Benchmate's default: a light field-notebook page that reads in sunlight, pine
 * ink, and cobalt for what can be touched.
 */
internal val LightBench =
    BenchColors(
        mat = Color(0xFFF2EFE6),
        grid = Color(0x2410302A),
        gridMajor = Color(0x3D10302A),
        ruler = Color(0x00000000),
        ink = Color(0xFF10302A),
        brass = Color(0xFF2550D9),
        brassButton = Color(0xFF2550D9),
        brassShadow = Color(0xFF1A3BA6),
        brassText = Color(0xFF1F44B8),
        onBrass = Color(0xFFFFFFFF),
        paper = Color(0xFFFFFFFF),
        onPaper = Color(0xFF10302A),
        onPaperMuted = Color(0xFF3E5A53),
        panel = Color(0xFFE6E2D6),
        card = Color(0x0F10302A),
        cardLine = Color(0x2E10302A),
        ghostLine = Color(0xFF10302A),
        title = Color(0xFF10302A),
        help = Color(0xFF3E5A53),
        reading = Color(0xFF1C3B34),
        plastic = Color(0xFFE8EEF0),
        contact = Color(0xFFF5C542),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = SlateBench.brassButton,
        onPrimary = SlateBench.onBrass,
        primaryContainer = Color(0xFF1F3A8F),
        onPrimaryContainer = Color(0xFFDDE4FF),
        secondary = SlateBench.help,
        onSecondary = SlateBench.ink,
        secondaryContainer = Color(0xFF24443C),
        onSecondaryContainer = Color(0xFFDCEDE7),
        tertiary = SlateBench.brass,
        onTertiary = SlateBench.onBrass,
        tertiaryContainer = Color(0xFF1F3A8F),
        onTertiaryContainer = Color(0xFFDDE4FF),
        error = Color(0xFFFF8A65),
        onError = SlateBench.ink,
        background = SlateBench.mat,
        onBackground = SlateBench.title,
        surface = SlateBench.mat,
        onSurface = Color(0xFFF1F6F4),
        surfaceVariant = Color(0xFF24443C),
        onSurfaceVariant = SlateBench.help,
        surfaceContainerLowest = Color(0xFF081612),
        surfaceContainerLow = SlateBench.panel,
        surfaceContainer = Color(0xFF173029),
        surfaceContainerHigh = Color(0xFF1D3831),
        surfaceContainerHighest = Color(0xFF26453D),
        outline = Color(0xFF84A39A),
        outlineVariant = Color(0xFF3F5F57),
    )

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = LightBench.brassButton,
        onPrimary = LightBench.onBrass,
        primaryContainer = Color(0xFFDDE4FF),
        onPrimaryContainer = Color(0xFF0A2178),
        secondary = LightBench.help,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDCE8E3),
        onSecondaryContainer = LightBench.ink,
        tertiary = LightBench.brassText,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDDE4FF),
        onTertiaryContainer = Color(0xFF0A2178),
        error = Color(0xFFD9541E),
        onError = Color(0xFFFFFFFF),
        background = LightBench.mat,
        onBackground = LightBench.ink,
        surface = LightBench.mat,
        onSurface = LightBench.ink,
        surfaceVariant = Color(0xFFE0DCCF),
        onSurfaceVariant = LightBench.help,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = LightBench.panel,
        surfaceContainer = Color(0xFFEAE6DB),
        surfaceContainerHigh = Color(0xFFE2DED1),
        surfaceContainerHighest = Color(0xFFD9D4C6),
        outline = Color(0xFF5E7A72),
        outlineVariant = Color(0xFFB9C4BF),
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
        correctContainer = Color(0xFF1C4434),
        onCorrectContainer = Color(0xFFD5F2DD),
        mistake = Color(0xFFFF8A65),
        onMistake = Color(0xFF10302A),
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
