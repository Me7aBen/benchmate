package io.github.me7aben.knack.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Sizes of the bench, measured on the design (a 390 × 844 dp phone). Screens use these instead of
 * their own numbers, so a change here moves every screen together.
 */
object Bench {
    /** Space between the screen edge and the content. */
    val Gutter = 18.dp

    /** Height of the top bar and size of its square buttons. */
    val BarHeight = 48.dp

    /** Corner of the top bar's square buttons. */
    val BarButtonRadius = 10.dp

    /** Gap between the top bar and a title under it. */
    val TitleGap = 14.dp

    /** Corner, outline and padding of a dark card on the mat. */
    val CardRadius = 10.dp
    val CardOutline = 1.5.dp
    val CardPaddingX = 16.dp
    val CardPaddingY = 14.dp

    /** Gap between stacked cards. */
    val CardGap = 14.dp

    /** Corner of a paper card (rows, answers, tags). */
    val PaperRadius = 8.dp

    /** The ink outline around paper, buttons and drawn objects. */
    val Ink = 2.dp

    /** The shadow under paper: none, the field bench is flat. */
    val PaperShadow = 0.dp

    /** The main button and its lip (none: buttons are flat). */
    val ButtonHeight = 64.dp
    val ButtonLip = 0.dp

    /** A paper row you tap (checklist item, answer). */
    val RowHeight = 64.dp

    /** A settings or stage row. */
    val ListRowHeight = 60.dp

    /** Space kept on the right of bottom buttons for the character. */
    val BuddyLane = 132.dp

    /** The character in the corner and its distance to the edges. */
    val BuddySize = 132.dp
    val BuddyEnd = 6.dp
    val BuddyBottom = 8.dp

    /** The hint coin and its distance to the edges. */
    val HintCoin = 58.dp
    val HintBottom = 22.dp

    /** Distance from the bottom edge to a bottom button. */
    val ButtonBottom = 40.dp

    /** Step progress bars. */
    val PillWidth = 22.dp
    val PillHeight = 10.dp
    val PillGap = 6.dp

    /** The badge for a critical step. */
    val BadgeRadius = 4.dp

    /** The bottom bar of the tabs. */
    val NavHeight = 72.dp

    /** Dots of the field notebook: one every 20 dp, a stronger one every 100 dp. */
    val GridMinor = 20.dp
    const val GRID_MAJOR_EVERY = 5
}
