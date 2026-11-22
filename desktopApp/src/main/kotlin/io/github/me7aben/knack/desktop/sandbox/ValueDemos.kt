package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.me7aben.knack.ui.interaction.Dial
import io.github.me7aben.knack.ui.interaction.HoldGauge
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.ValueSlider
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TORQUE_TARGET = 2.5f
private const val TORQUE_TOLERANCE = 0.2f
private const val STRIP_TARGET = 12f
private const val STRIP_TOLERANCE = 1f
private const val PERCENT = 100
private const val FLOAT_SLACK = 1e-4f
private const val TENTHS = 10

private fun oneDecimal(value: Float) = (value * TENTHS).roundToInt().toFloat() / TENTHS

private val CrimpWindow = 0.7f..0.9f

private fun markFor(
    value: Float,
    target: Float,
    tolerance: Float,
) = if (abs(value - target) <= tolerance + FLOAT_SLACK) Mark.Correct else Mark.Critical

@Composable
internal fun SetValueDemo(modifier: Modifier = Modifier) {
    var torque by remember { mutableFloatStateOf(0f) }
    var strip by remember { mutableFloatStateOf(0f) }
    var checked by remember { mutableStateOf(false) }

    DemoCard("Set a value", "Torque 2.5 N·m (±0.2) on the dial; strip 12 mm (±1) on the slider.", modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Dial(
                value = torque,
                onValueChange = {
                    torque = it
                    checked = false
                },
                valueRange = 0f..5f,
                step = 0.1f,
                band = if (checked) (TORQUE_TARGET - TORQUE_TOLERANCE)..(TORQUE_TARGET + TORQUE_TOLERANCE) else null,
                mark = if (checked) markFor(torque, TORQUE_TARGET, TORQUE_TOLERANCE) else Mark.None,
                format = { "${oneDecimal(it)} N·m" },
                modifier = Modifier.testTag("dial"),
            )
        }
        ValueSlider(
            value = strip,
            onValueChange = {
                strip = it
                checked = false
            },
            valueRange = 0f..30f,
            step = 0.5f,
            band = if (checked) (STRIP_TARGET - STRIP_TOLERANCE)..(STRIP_TARGET + STRIP_TOLERANCE) else null,
            mark = if (checked) markFor(strip, STRIP_TARGET, STRIP_TOLERANCE) else Mark.None,
            format = { "${oneDecimal(it)} mm" },
            modifier = Modifier.fillMaxWidth().testTag("slider"),
        )
        Button(onClick = { checked = true }, modifier = Modifier.testTag("value-check")) { Text("Check") }
        Status("Torque ${oneDecimal(torque)} · strip $strip", "value-status")
    }
}

@Composable
internal fun HoldDemo(modifier: Modifier = Modifier) {
    var released by remember { mutableStateOf<Float?>(null) }
    val mark = released?.let { if (it in CrimpWindow) Mark.Correct else Mark.Critical } ?: Mark.None

    DemoCard("Hold", "Crimp: hold the button and let go while the gauge is in the band (70–90 %).", modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HoldGauge(
                onRelease = { released = it },
                window = CrimpWindow,
                mark = mark,
                modifier = Modifier.fillMaxWidth().testTag("hold"),
            )
        }
        val status =
            when {
                released == null -> "Not crimped yet"
                mark == Mark.Correct -> "Good crimp at ${(released!! * PERCENT).roundToInt()} %"
                else -> "Released at ${(released!! * PERCENT).roundToInt()} %, outside the band"
            }
        Status(status, "hold-status")
        Text(
            "Release in the band = right; too early or held to 100 % = wrong.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
