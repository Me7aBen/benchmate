package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.interaction.CutRuler
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.RulerOrigin
import io.github.me7aben.knack.ui.kit.drawStripScene
import io.github.me7aben.knack.ui.kit.drawTrimScene

/** Room left of zero for the jacket the wires come out of. */
private const val TRIM_LEAD_IN = 0.2f

/** A set-value step drawn as a cable on a ruler: slide the cutter to the length. */
@Composable
internal fun CableBench(
    session: PracticeSession,
    step: Step.SetValue,
    modifier: Modifier,
    mark: Mark,
) {
    val strip = step.scene == Scenes.CABLE_STRIP
    CutRuler(
        value = (session.displayedDraft as Draft.Value).value.toFloat(),
        onValueChange = { session.edit(Draft.Value(it.toDouble())) },
        valueRange = step.min.toFloat()..step.max.toFloat(),
        modifier = modifier.widthIn(max = 560.dp).testTag("step-ruler"),
        step = step.step.toFloat(),
        mark = mark,
        format = { v -> formatWithUnit(v, step) },
        // Stripping is measured from the cable's end (right); trimming from the jacket's edge (left).
        origin = if (strip) RulerOrigin.Right else RulerOrigin.Left,
        leadIn = if (strip) 0f else TRIM_LEAD_IN,
    ) { geometry ->
        if (strip) drawStripScene(geometry) else drawTrimScene(geometry, step.max.toFloat())
    }
}
