@file:Suppress("MagicNumber") // Each drawing is laid out in fractions of its card; the numbers are the drawing.

package io.github.me7aben.knack.ui.catalog

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.InkWidth

// --- Kit drawings: thick ink outline over flat fills, like every object on the bench. ---

internal fun DrawScope.drawConnectorArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.1f
    val h = size.height * 0.62f
    val left = center.x - w / 2
    val top = size.height * 0.12f
    val corner = CornerRadius(10.dp.toPx())
    drawRoundRect(bench.plastic, Offset(left, top), Size(w, h), corner)
    val pin = w / 11
    val wires =
        listOf(
            Color(0xFFF2A65A),
            Color(0xFFE8711A),
            Color(0xFF7FC48A),
            Color(0xFF1F5FBF),
            Color(0xFF8DB3E8),
            Color(0xFF2E8B4A),
            Color(0xFFC99A6B),
            Color(0xFF7A4A21),
        )
    wires.forEachIndexed { i, color ->
        val x = left + pin * (1.5f + i)
        drawRect(bench.contact, Offset(x - pin * 0.35f, top + h * 0.08f), Size(pin * 0.7f, h * 0.22f))
        drawRect(color, Offset(x - pin * 0.3f, top + h * 0.34f), Size(pin * 0.6f, h * 0.6f))
    }
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
    val cable = Size(w * 0.36f, size.height * 0.24f)
    val cableTop = Offset(center.x - cable.width / 2, top + h - ink)
    drawRoundRect(Color(0xFF3A4246), cableTop, cable, CornerRadius(4.dp.toPx()))
    drawRoundRect(bench.ink, cableTop, cable, CornerRadius(4.dp.toPx()), style = Stroke(ink))
}

/** A small breadboard with a resistor and a lit red LED. */
internal fun DrawScope.drawBreadboardArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.2f
    val h = size.height * 0.7f
    val left = center.x - w / 2
    val top = size.height * 0.14f
    val corner = CornerRadius(8.dp.toPx())
    drawRoundRect(Color(0xFFF7F4EC), Offset(left, top), Size(w, h), corner)
    drawLine(
        Color(0xFFD9534F),
        Offset(left + w * 0.08f, top + h * 0.12f),
        Offset(left + w * 0.92f, top + h * 0.12f),
        ink,
    )
    drawLine(
        Color(0xFF3B6FD9),
        Offset(left + w * 0.08f, top + h * 0.88f),
        Offset(left + w * 0.92f, top + h * 0.88f),
        ink,
    )
    val dot = w / 40
    for (row in 0 until 4) {
        for (col in 0 until 9) {
            drawCircle(
                Color(0xFF2B3035),
                dot,
                Offset(left + w * (0.12f + col * 0.095f), top + h * (0.3f + row * 0.14f)),
            )
        }
    }
    val resistorTop = Offset(left + w * 0.3f, top + h * 0.28f)
    drawRoundRect(Color(0xFFE8D3A6), resistorTop, Size(w * 0.09f, h * 0.4f), CornerRadius(4.dp.toPx()))
    drawRect(Color(0xFFE8711A), resistorTop + Offset(0f, h * 0.08f), Size(w * 0.09f, h * 0.05f))
    drawRect(Color(0xFF7A4A21), resistorTop + Offset(0f, h * 0.2f), Size(w * 0.09f, h * 0.05f))
    drawRoundRect(
        bench.ink,
        resistorTop,
        Size(w * 0.09f, h * 0.4f),
        CornerRadius(4.dp.toPx()),
        style =
            Stroke(
                ink * 0.7f,
            ),
    )
    val led = Offset(left + w * 0.62f, top + h * 0.5f)
    drawCircle(Color(0x66FF8A80), h * 0.34f, led)
    drawCircle(Color(0xFFFF5A4F), h * 0.16f, led)
    drawCircle(bench.ink, h * 0.16f, led, style = Stroke(ink * 0.8f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
}

internal fun DrawScope.drawToolboxArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.3f
    val h = size.height * 0.5f
    val left = center.x - w / 2
    val top = size.height * 0.38f
    val handle = Size(w * 0.4f, h * 0.5f)
    drawRoundRect(
        bench.ink,
        Offset(center.x - handle.width / 2, top - handle.height * 0.8f),
        handle,
        CornerRadius(6.dp.toPx()),
        style = Stroke(ink * 2),
    )
    drawRoundRect(Color(0xFFC62828), Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()))
    drawRect(Color(0xFF9E1F1F), Offset(left, top + h * 0.35f), Size(w, h * 0.12f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()), style = Stroke(ink))
    drawRoundRect(
        bench.contact,
        Offset(center.x - w * 0.08f, top + h * 0.28f),
        Size(w * 0.16f, h * 0.26f),
        CornerRadius(3f),
    )
}

/** A tiny QR-like square: the sign for "scan or type the teacher's code". */
internal fun DrawScope.drawQrGlyph(color: Color) {
    val s = size.minDimension
    val cell = s / 7
    val stroke = Stroke(cell * 0.9f)
    listOf(Offset(0f, 0f), Offset(cell * 4, 0f), Offset(0f, cell * 4)).forEach {
        drawRect(color, it + Offset(cell * 0.45f, cell * 0.45f), Size(cell * 2.1f, cell * 2.1f), style = stroke)
    }
    drawRect(color, Offset(cell * 4.5f, cell * 4.5f), Size(cell * 2, cell * 2))
}
