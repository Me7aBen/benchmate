package io.github.me7aben.knack.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.breadboard_off
import io.github.me7aben.knack.resources.breadboard_on
import io.github.me7aben.knack.resources.breadboard_power_state
import io.github.me7aben.knack.resources.breadboard_tap
import io.github.me7aben.knack.resources.breadboard_zone_led
import io.github.me7aben.knack.resources.breadboard_zone_resistor
import io.github.me7aben.knack.resources.breadboard_zone_switch
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.TapZone
import io.github.me7aben.knack.ui.interaction.VerdictFeedback
import io.github.me7aben.knack.ui.interaction.hitTest
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B

private val PowerMinTouch = 48.dp

/**
 * The finished circuit on the breadboard, to tap a part of it (the supply switch, to power it
 * on). [zones] are in normalized coordinates of the drawing; a tap reports the zone under it to
 * [onZoneTapped]. With [lit] the supply is on and the LED glows. [marks] rings wrongly tapped zones.
 */
@Composable
fun BreadboardPowerScene(
    zones: List<TapZone>,
    onZoneTapped: (String) -> Unit,
    modifier: Modifier = Modifier,
    lit: Boolean = false,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    VerdictFeedback(marks)
    val currentOnZone by rememberUpdatedState(onZoneTapped)
    val currentZones by rememberUpdatedState(zones)
    val feedback = rememberFeedback()
    val text = rememberTextMeasurer(SceneText.CACHE)
    val description =
        stringResource(
            Res.string.breadboard_power_state,
            stringResource(if (lit) Res.string.breadboard_on else Res.string.breadboard_off),
        )
    val zoneNames = zoneNames()
    val actions =
        zones.map { zone ->
            CustomAccessibilityAction(stringResource(Res.string.breadboard_tap, zoneNames[zone.id] ?: zone.id)) {
                currentOnZone(zone.id)
                true
            }
        }
    Canvas(
        modifier
            .semantics {
                contentDescription = description
                if (enabled) customActions = actions
            }.pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { tap ->
                    val (scale, offset) = B.fit(size.toSize())
                    val point = (tap - offset) / scale
                    val zone =
                        hitTest(currentZones, point, B.DesignSize, PowerMinTouch.toPx() / scale)
                            ?: return@detectTapGestures
                    feedback.play(FeedbackEvent.Tick)
                    currentOnZone(zone.id)
                }
            },
    ) {
        val (scale, offset) = B.fit(size)
        withTransform({
            translate(offset.x, offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawBuiltCircuit(BuiltPlacement, lit = lit, text = text)
            zones.filter { marks[it.id]?.let { mark -> mark != Mark.None } == true }.forEach { zone ->
                val rect = zone.toRect(B.DesignSize)
                drawZoneMark(rect.center, marks.getValue(zone.id))
            }
        }
    }
}

@Composable
private fun zoneNames(): Map<String, String> =
    mapOf(
        "switch" to stringResource(Res.string.breadboard_zone_switch),
        "led" to stringResource(Res.string.breadboard_zone_led),
        "resistor" to stringResource(Res.string.breadboard_zone_resistor),
    )

private fun DrawScope.drawZoneMark(
    center: Offset,
    mark: Mark,
) = drawCircle(
    if (mark == Mark.Critical) SceneInk.Critical else SceneInk.Mistake,
    ZONE_MARK_RADIUS,
    center,
    style = Stroke(ZONE_MARK_RING),
)

private const val ZONE_MARK_RADIUS = 24f
private const val ZONE_MARK_RING = 4f
