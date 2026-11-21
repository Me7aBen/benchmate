package io.github.me7aben.knack.ui.buddy

import androidx.compose.runtime.Immutable

internal enum class Mouth { Line, Smile, Grin, Frown, Oh }

internal enum class Eyes { Open, Arcs, Wide }

/**
 * How the buddy is drawn for a mood: face, arms (degrees from hanging straight down, outward is
 * positive), the selector knob, and the extras (light bulb, sweat drop, sparkles).
 */
@Immutable
internal data class BuddyPose(
    val eyes: Eyes,
    val mouth: Mouth,
    val leftArm: Float,
    val rightArm: Float,
    val knob: Float,
    val bulb: Boolean = false,
    val sweat: Boolean = false,
    val sparkles: Boolean = false,
)

internal fun poseFor(state: BuddyState): BuddyPose =
    when (state.mood) {
        Mood.Calm -> BuddyPose(Eyes.Open, Mouth.Line, leftArm = 20f, rightArm = 20f, knob = 0f)
        Mood.Happy -> BuddyPose(Eyes.Arcs, Mouth.Smile, leftArm = 55f, rightArm = 55f, knob = 35f)
        Mood.Celebrating ->
            BuddyPose(Eyes.Arcs, Mouth.Grin, leftArm = 150f, rightArm = 150f, knob = 90f, sparkles = true)
        Mood.Worried ->
            BuddyPose(
                Eyes.Wide,
                if (state.alarmed) Mouth.Oh else Mouth.Frown,
                leftArm = 8f,
                rightArm = 8f,
                knob = -45f,
                sweat = true,
            )
        Mood.Hinting -> BuddyPose(Eyes.Open, Mouth.Oh, leftArm = 25f, rightArm = 160f, knob = 20f, bulb = true)
    }
