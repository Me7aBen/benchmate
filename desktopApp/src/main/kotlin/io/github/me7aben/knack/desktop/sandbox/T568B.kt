package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.ui.graphics.Color
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.Swatch

/** The eight wires of a T568B termination, pin 1 to pin 8. Sample data for the sandbox. */
internal object T568B {
    private val White = Color(0xFFF4F3EE)
    private val Orange = Color(0xFFE8711A)
    private val Green = Color(0xFF2E8B3E)
    private val Blue = Color(0xFF1F5FBF)
    private val Brown = Color(0xFF7A4A21)

    private val wires: List<Triple<String, String, WireColor>> =
        listOf(
            Triple("white-orange", "White / orange", WireColor(White, Orange)),
            Triple("orange", "Orange", WireColor(Orange)),
            Triple("white-green", "White / green", WireColor(White, Green)),
            Triple("blue", "Blue", WireColor(Blue)),
            Triple("white-blue", "White / blue", WireColor(White, Blue)),
            Triple("green", "Green", WireColor(Green)),
            Triple("white-brown", "White / brown", WireColor(White, Brown)),
            Triple("brown", "Brown", WireColor(Brown)),
        )

    val ids: List<String> = wires.map { it.first }

    val colors: List<WireColor> = wires.map { it.third }

    val items: List<OrderItem> =
        wires.map { (id, label, color) -> OrderItem(id, label, Swatch(color.base, color.stripe)) }
}
