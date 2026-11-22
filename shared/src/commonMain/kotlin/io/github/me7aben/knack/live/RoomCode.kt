package io.github.me7aben.knack.live

import kotlin.jvm.JvmInline
import kotlin.random.Random

/** The 4-digit code students type to join the teacher's room, e.g. "0427" (leading zeros kept). */
@JvmInline
value class RoomCode private constructor(
    val digits: String,
) {
    override fun toString(): String = digits

    companion object {
        const val LENGTH = 4
        private const val COMBINATIONS = 10_000

        /** The code in [text] (spaces around are ignored), or null unless it is exactly 4 ASCII digits. */
        fun parse(text: String?): RoomCode? =
            text
                ?.trim()
                ?.takeIf { it.length == LENGTH && it.all { c -> c in '0'..'9' } }
                ?.let(::RoomCode)

        fun random(random: Random = Random.Default): RoomCode =
            RoomCode(random.nextInt(COMBINATIONS).toString().padStart(LENGTH, '0'))
    }
}
