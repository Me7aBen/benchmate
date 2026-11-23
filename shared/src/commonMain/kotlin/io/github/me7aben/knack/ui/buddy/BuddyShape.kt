@file:Suppress("MagicNumber") // The shape table is the character design: every number is a measure in the design box.

package io.github.me7aben.knack.ui.buddy

import androidx.compose.runtime.Immutable

/**
 * Every number that draws the buddy, in a 240 x 230 design box. The buddy is one soft mass with
 * no mouth: an emotion is where the mass goes (the flippers are lobes of the same body that slide
 * around it), how the body squashes or dents, and how the eye rings are cut. Because everything is
 * a number, two shapes blend into each other with a spring.
 *
 * @property rx half width of the body.
 * @property ry half height of the body.
 * @property cy vertical center of the body.
 * @property spread how much the bottom of the body spills outwards (sad).
 * @property top stretch of the upper half.
 * @property bottom stretch of the lower half.
 * @property lean how far the top leans to the right (pointing at something).
 * @property dent how far the top of the body is pushed in (determined).
 * @property leftAngle where the left lobe sits on the body, in degrees (0 = right, 90 = down).
 * @property rightAngle where the right lobe sits on the body.
 * @property lobeDistance how far out the lobes sit, times the body radius.
 * @property lobeSize lobe size factor.
 * @property cut how much of each eye ring is cut from the top (0 = round, 1 = closed).
 * @property slope tilt of the cut: positive drops the outer side (sad, worried), negative the inner
 *   side (determined).
 * @property gazeX pupils left (-1) to right (1).
 * @property gazeY pupils up (-1) to down (1).
 * @property pupil pupil size factor.
 * @property happy above 0.5 the eyes become happy arcs.
 */
@Immutable
internal data class BuddyShape(
    val rx: Float,
    val ry: Float,
    val cy: Float,
    val spread: Float = 0f,
    val top: Float = 1f,
    val bottom: Float = 1f,
    val lean: Float = 0f,
    val dent: Float = 0f,
    val leftAngle: Float,
    val rightAngle: Float,
    val lobeDistance: Float,
    val lobeSize: Float = 1f,
    val cut: Float = 0f,
    val slope: Float = 0f,
    val gazeX: Float = 0f,
    val gazeY: Float = 0f,
    val pupil: Float = 1f,
    val happy: Float = 0f,
) {
    /** The shape [t] of the way to [to]; [t] may overshoot 1 (springs bounce). Happy eyes snap. */
    fun lerp(
        to: BuddyShape,
        t: Float,
    ): BuddyShape {
        fun mix(
            a: Float,
            b: Float,
        ) = a + (b - a) * t
        return BuddyShape(
            rx = mix(rx, to.rx),
            ry = mix(ry, to.ry),
            cy = mix(cy, to.cy),
            spread = mix(spread, to.spread),
            top = mix(top, to.top),
            bottom = mix(bottom, to.bottom),
            lean = mix(lean, to.lean),
            dent = mix(dent, to.dent),
            leftAngle = mix(leftAngle, to.leftAngle),
            rightAngle = mix(rightAngle, to.rightAngle),
            lobeDistance = mix(lobeDistance, to.lobeDistance),
            lobeSize = mix(lobeSize, to.lobeSize),
            cut = mix(cut, to.cut).coerceIn(0f, 1f),
            slope = mix(slope, to.slope),
            gazeX = mix(gazeX, to.gazeX),
            gazeY = mix(gazeY, to.gazeY),
            pupil = mix(pupil, to.pupil),
            happy = if (t >= HALF) to.happy else happy,
        )
    }

    private companion object {
        const val HALF = 0.5f
    }
}

/** The faces the buddy can make. Which one shows is decided by rules ([expressionFor]), never guessed. */
enum class Expression(
    internal val shape: BuddyShape,
) {
    Calm(BuddyShape(62f, 56f, 130f, leftAngle = 150f, rightAngle = 30f, lobeDistance = .98f, gazeX = .2f, gazeY = .3f)),
    Happy(
        BuddyShape(
            60f,
            59f,
            126f,
            top = 1.03f,
            leftAngle = -140f,
            rightAngle = -40f,
            lobeDistance = .95f,
            gazeY = -.5f,
        ),
    ),
    Party(
        BuddyShape(
            62f,
            56f,
            128f,
            leftAngle = -118f,
            rightAngle = -62f,
            lobeDistance = .9f,
            lobeSize = 1.08f,
            happy = 1f,
        ),
    ),
    Sad(
        BuddyShape(
            72f,
            45f,
            150f,
            spread = .12f,
            top = .92f,
            bottom = .95f,
            leftAngle = 104f,
            rightAngle = 76f,
            lobeDistance = .74f,
            lobeSize = 1.12f,
            cut = .36f,
            slope = .55f,
            gazeX = .15f,
            gazeY = .75f,
            pupil = .95f,
        ),
    ),
    Worried(
        BuddyShape(
            54f,
            57f,
            132f,
            leftAngle = 122f,
            rightAngle = 58f,
            lobeDistance = .56f,
            lobeSize = .85f,
            cut = .16f,
            slope = .45f,
            gazeX = -.8f,
            gazeY = -.2f,
            pupil = .9f,
        ),
    ),
    Focus(
        BuddyShape(
            72f,
            49f,
            140f,
            spread = .04f,
            dent = 13f,
            leftAngle = 178f,
            rightAngle = 2f,
            lobeDistance = 1f,
            lobeSize = 1.08f,
            cut = .42f,
            slope = -.8f,
            gazeY = .45f,
            pupil = .95f,
        ),
    ),
    Hint(
        BuddyShape(
            62f,
            57f,
            130f,
            lean = 12f,
            leftAngle = 160f,
            rightAngle = -38f,
            lobeDistance = 1.04f,
            gazeX = .9f,
            gazeY = -.6f,
        ),
    ),
}

/**
 * The face for a [BuddyState], by rule: a critical mistake makes it sad, a common one worried, a
 * hint makes it point, right answers make it happy and every third in a row (or a finished
 * practice) makes it celebrate. When nothing is happening it is calm, or focused while the learner
 * works on a step that asks for it (e.g. a critical one).
 */
fun expressionFor(state: BuddyState): Expression =
    when (state.mood) {
        Mood.Calm -> if (state.focused) Expression.Focus else Expression.Calm
        Mood.Happy -> Expression.Happy
        Mood.Celebrating -> Expression.Party
        Mood.Worried -> if (state.alarmed) Expression.Sad else Expression.Worried
        Mood.Hinting -> Expression.Hint
    }

/** The short sign the buddy shows on its belly. Longer messages go in a [BuddyThought]. */
sealed interface BellyGlyph {
    /** A drawn check mark. */
    data object Check : BellyGlyph

    /** A short sign, at most a few characters: "?", "−2". */
    data class Sign(
        val text: String,
    ) : BellyGlyph
}

/** The default belly sign for a [BuddyState]: a check after a right answer, "?" with a hint. */
fun bellyFor(state: BuddyState): BellyGlyph? =
    when (state.mood) {
        Mood.Happy -> BellyGlyph.Check
        Mood.Hinting -> BellyGlyph.Sign("?")
        Mood.Calm, Mood.Celebrating, Mood.Worried -> null
    }
