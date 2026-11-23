package io.github.me7aben.knack.model

/**
 * Drawn scenes a step can ask for with its optional `scene` field. A scene only changes how the
 * step is shown: the answer, the checking and the scoring stay those of the step type. The app
 * draws the generic component when a step has no scene.
 */
object Scenes {
    /** An order step done by seating the wires of an RJ45 plug, pin 1 to pin 8. */
    const val RJ45_PLUG = "rj45-plug"

    /** A hold step done by squeezing the handles of a crimping tool. */
    const val CRIMPER = "crimper"

    /** The scenes an order step accepts. */
    val forOrder: Set<String> = setOf(RJ45_PLUG)

    /** The scenes a hold step accepts. */
    val forHold: Set<String> = setOf(CRIMPER)

    /** The plug has eight slots, so its order step must have eight items. */
    const val RJ45_PLUG_SLOTS = 8
}
