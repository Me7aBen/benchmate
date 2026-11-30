package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.graphics.Color

/** Colors of the bench scenes, from the bench direction's tokens. */
internal object SceneInk {
    val Ink = Color(0xFF10302A)
    val PlugBody = Color(0xFFE8EEF0)
    val PlugShine = Color(0xFFF7FAFB)
    val PlugLatch = Color(0xFFDDE5E8)
    val Contact = Color(0xFFF5C542)
    val Brass = Color(0xFF2550D9)
    val BrassButton = Color(0xFF2550D9)
    val BrassGlow = Color(0x662550D9)
    val BrassDeep = Color(0xFF1A3BA6)
    val EmptySlot = Color(0xFFA7B1AE)
    val Mistake = Color(0xFFFF8A65)
    val MistakeFill = Color(0xFFFFF3E0)
    val MistakeMark = Color(0xFFD9481A)
    val MistakeNumber = Color(0xFFFFDAD5)
    val Critical = Color(0xFFC62828)
    val Copper = Color(0xFFE0A04A)
    val Jacket = Color(0xFF3A4247)
    val JacketRim = Color(0xFF4A535A)
    val JacketPrint = Color(0xFF9FB0AB)
    val Shadow = Color(0x59000000)
    val White = Color.White
    val Help = Color(0xFFC9D3D0)
    val TooHardText = Color(0xFFFFB4A6)
    val HandleRed = Color(0xFFD32F2F)
    val HandleShade = Color(0xFFB71C1C)
    val Steel = Color(0xFF7C878D)
    val SteelDark = Color(0xFF5E6A70)
    val Cavity = Color(0xFF2A2F33)
    val PlugFoot = Color(0xFFB7C3C8)
    val GaugeTrack = Color(0xFF8FA3AD)
    val Window = Color(0xFF2E7D32)

    /** The wire colors seen through the plug in the crimper's die, pin 1 to pin 8 (T568B). */
    val DiePins =
        listOf(
            Color(0xFFE66A1F),
            Color(0xFFE66A1F),
            Color(0xFF1E7A46),
            Color(0xFF1D5FA7),
            Color(0xFF1D5FA7),
            Color(0xFF1E7A46),
            Color(0xFF7A4B2A),
            Color(0xFF7A4B2A),
        )
}
