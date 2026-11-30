package io.github.me7aben.knack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.atkinson_hyperlegible_bold
import io.github.me7aben.knack.resources.atkinson_hyperlegible_regular
import io.github.me7aben.knack.resources.dm_sans_bold
import io.github.me7aben.knack.resources.dm_sans_extrabold
import io.github.me7aben.knack.resources.dm_sans_regular
import org.jetbrains.compose.resources.Font

/**
 * Benchmate's family for everything: DM Sans (SIL Open Font License), a low-contrast geometric sans
 * with open shapes that stays clear at arm's length in daylight.
 */
@Composable
fun dmSans(): FontFamily =
    FontFamily(
        Font(Res.font.dm_sans_regular, FontWeight.Normal),
        Font(Res.font.dm_sans_bold, FontWeight.Bold),
        Font(Res.font.dm_sans_extrabold, FontWeight.ExtraBold),
    )

/**
 * The family Knack uses: Atkinson Hyperlegible (SIL Open Font License), designed so similar
 * letters and digits never look alike. Numbers use tabular figures so counters do not jump.
 */
@Composable
fun atkinsonHyperlegible(): FontFamily =
    FontFamily(
        Font(Res.font.atkinson_hyperlegible_regular, FontWeight.Normal),
        Font(Res.font.atkinson_hyperlegible_bold, FontWeight.Bold),
    )

/**
 * The type scale, the only place text sizes are set. Sentence case everywhere and nothing under
 * 15 sp, so every word reads at arm's length on a bench. Sizes follow the design's table (72 / 28 /
 * 19 / 18 / 16–17 / 15) plus the large figures its drawings use (44 for counters, 32 for the first
 * run, 30 for a verdict, 22 for the top bar).
 */
object TypeScale {
    /** The grade on the result screen. */
    val Grade = 72.sp

    /** Big counters: the streak, the class average. */
    val Figure = 44.sp

    /** The first-run headline. */
    val Hero = 32.sp

    /** A verdict on a tag ("Not passed") and the desktop screen titles. */
    val Display = 30.sp

    /** Step and screen titles. */
    val Title = 28.sp

    /** The word in the top bar of a tab ("Progress", "Benchmate"). */
    val Bar = 22.sp

    /** The main button. */
    val Button = 19.sp

    /** Body text, rows and answers. */
    val Body = 18.sp

    /** The line under a step title and short lists. */
    val Caption = 17.sp

    /** Help text in cards and section labels. */
    val Help = 16.sp

    /** The smallest text anywhere: chips, captions under a row, the hint button's word. */
    val Minimum = 15.sp
}

private const val TABULAR = "tnum"
private const val LINE_HEIGHT = 1.3f
private const val TITLE_LINE_HEIGHT = 1.15f
private const val READING_LINE_HEIGHT = 1.42f
private const val FIGURE_LINE_HEIGHT = 1.05f

private fun style(
    family: FontFamily,
    size: TextUnit,
    weight: FontWeight,
    lineHeight: Float = LINE_HEIGHT,
) = TextStyle(
    fontFamily = family,
    fontSize = size,
    fontWeight = weight,
    lineHeight = (size.value * lineHeight).sp,
    letterSpacing = 0.em,
    fontFeatureSettings = TABULAR,
)

/** The text roles of the bench. Screens pick a role, never a size. */
@Immutable
data class BenchType(
    val grade: TextStyle,
    val figure: TextStyle,
    val hero: TextStyle,
    val display: TextStyle,
    val title: TextStyle,
    val bar: TextStyle,
    val button: TextStyle,
    val bodyBold: TextStyle,
    val body: TextStyle,
    val reading: TextStyle,
    val captionBold: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val help: TextStyle,
    val smallBold: TextStyle,
    val small: TextStyle,
)

@Composable
internal fun benchType(): BenchType {
    val f = dmSans()
    return BenchType(
        grade = style(f, TypeScale.Grade, FontWeight.ExtraBold, FIGURE_LINE_HEIGHT),
        figure = style(f, TypeScale.Figure, FontWeight.Bold, FIGURE_LINE_HEIGHT),
        hero = style(f, TypeScale.Hero, FontWeight.Bold, TITLE_LINE_HEIGHT),
        display = style(f, TypeScale.Display, FontWeight.Bold, TITLE_LINE_HEIGHT),
        title = style(f, TypeScale.Title, FontWeight.Bold, TITLE_LINE_HEIGHT),
        bar = style(f, TypeScale.Bar, FontWeight.Bold),
        button = style(f, TypeScale.Button, FontWeight.ExtraBold),
        bodyBold = style(f, TypeScale.Body, FontWeight.Bold),
        body = style(f, TypeScale.Body, FontWeight.Normal),
        reading = style(f, TypeScale.Body, FontWeight.Normal, READING_LINE_HEIGHT),
        captionBold = style(f, TypeScale.Caption, FontWeight.Bold),
        caption = style(f, TypeScale.Caption, FontWeight.Normal),
        label = style(f, TypeScale.Help, FontWeight.Bold),
        help = style(f, TypeScale.Help, FontWeight.Normal),
        smallBold = style(f, TypeScale.Minimum, FontWeight.Bold),
        small = style(f, TypeScale.Minimum, FontWeight.Normal),
    )
}

/** Material 3 slots filled from the same roles, for any Material component that reads them. */
internal fun BenchType.toMaterial() =
    Typography(
        displayLarge = grade,
        displayMedium = figure,
        displaySmall = hero,
        headlineLarge = display,
        headlineMedium = title,
        headlineSmall = bar,
        titleLarge = button,
        titleMedium = bodyBold,
        titleSmall = captionBold,
        bodyLarge = body,
        bodyMedium = help,
        bodySmall = small,
        labelLarge = button,
        labelMedium = label,
        labelSmall = smallBold,
    )

/** Style for numbers the learner reads off a dial or counter. */
val NumericStyle: TextStyle
    @Composable get() = KnackTheme.type.title
