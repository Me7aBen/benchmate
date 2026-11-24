package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.breadboard_next
import io.github.me7aben.knack.ui.interaction.HoldGauge
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.TapMode
import io.github.me7aben.knack.ui.kit.BreadboardPowerScene
import io.github.me7aben.knack.ui.kit.BreadboardScene
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.kit.CrimperScene
import io.github.me7aben.knack.ui.kit.PlugGeometry
import io.github.me7aben.knack.ui.kit.Rj45PlugScene
import io.github.me7aben.knack.ui.kit.TraceScene
import io.github.me7aben.knack.ui.kit.TraceStop
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * An order step on the RJ45 plug. Seating the last wire submits the order (pin 1 to pin 8), so
 * the step needs no check button. The marks of the misplaced wires are drawn on the slots where
 * those wires belong, and the hint lights the first slot still to fix.
 */
@Composable
internal fun PlugBench(
    session: PracticeSession,
    step: Step.Order,
    kit: BundledKit,
    language: String,
) {
    val slots = (session.displayedDraft as Draft.Slots).itemIds
    val slotMarks =
        session.marks
            .mapNotNull { (id, mark) ->
                step.correctOrder
                    .indexOf(id)
                    .takeIf { it >= 0 }
                    ?.let { it to mark }
            }.toMap()
    Rj45PlugScene(
        wires = StepItems.orderItems(step, Draft.Ordered(step.items.map { it.id }), language, kit.swatchFor),
        slots = slots,
        onSlotsChange = { changed ->
            val draft = Draft.Slots(changed)
            session.edit(draft)
            StepBinding.answerFor(step, draft)?.let { session.submit(step.id, it) }
        },
        modifier = Modifier.fillMaxSize().testTag("step-plug"),
        slotMarks = slotMarks,
        checked = session.showingMistake,
        highlightSlot = if (session.state.hintVisible) PlugGeometry.nextSlotToFix(slots, step.correctOrder) else null,
    )
}

/** A hold step: on the crimper scene when the step asks for it, else on the hold button. */
@Composable
internal fun HoldBench(
    session: PracticeSession,
    step: Step.Hold,
    centered: Modifier,
) {
    val mark = session.marks.values.firstOrNull() ?: Mark.None
    val release: (Float) -> Unit = { session.submit(step.id, StepBinding.released(it)) }
    val window = step.windowStart..step.windowEnd
    if (step.scene == Scenes.CRIMPER) {
        CrimperScene(window, release, Modifier.fillMaxSize().testTag("step-crimper"), mark = mark)
    } else {
        HoldGauge(
            onRelease = release,
            window = window,
            modifier = centered.widthIn(max = 420.dp).testTag("step-hold"),
            fillMillis = step.fillMillis.toInt(),
            mark = mark,
        )
    }
}

/**
 * A drag-to-target step on the breadboard. The check button submits the build once every part
 * is placed. The tray outlines the next part in the package's order (free order still works).
 * In practice mode only, the right spans pulse after a wrong build (for the misplaced parts) or a
 * hint (for the first part not where it belongs); an exam shows only which positions are possible.
 */
@Composable
internal fun BreadboardBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) {
    val placed = (session.displayedDraft as Draft.Placed).pieceToTarget
    BreadboardScene(
        pieces = StepItems.dragPieces(step, language),
        targets = StepItems.dropTargets(step, language),
        placement = placed,
        onPlacementChange = { session.edit(Draft.Placed(it)) },
        modifier = Modifier.fillMaxSize().testTag("step-breadboard"),
        marks = session.marks,
        pulse = pulseSpans(session, step, placed),
        next = nextPiece(step, placed),
    )
}

/** The first piece, in the package's order, that is not on the board yet. */
internal fun nextPiece(
    step: Step.DragToTarget,
    placed: Map<String, String>,
): String? = step.pieces.firstOrNull { it.id !in placed }?.id

/**
 * The spans to pulse, practice mode only (never in an exam): the right span of every part the last
 * check found wrong, until that part is there, and after a hint the right span of the first part
 * not where it belongs. The pulse stays after the critical pause is dismissed, when it is needed.
 */
internal fun pulseSpans(
    session: PracticeSession,
    step: Step.DragToTarget,
    placed: Map<String, String>,
): List<String> {
    if (session.mode != Mode.Practice) return emptyList()
    val wrong =
        session.state.lastCheck
            ?.takeIf { !it.correct }
            ?.wrongIds
            .orEmpty()
    val fromMistake = wrong.filter { placed[it] != step.placement[it] }.mapNotNull(step.placement::get)
    val fromHint =
        step.pieces
            .firstOrNull { placed[it.id] != step.placement[it.id] }
            ?.takeIf { session.state.hintVisible }
            ?.let { step.placement[it.id] }
    return (fromMistake + listOfNotNull(fromHint)).distinct()
}

/** The instruction line under the title for a step on a scene, or null to keep the default. */
@Composable
internal fun sceneCaption(
    session: PracticeSession,
    step: Step,
    language: String,
): String? {
    val build = (step as? Step.DragToTarget)?.takeIf { it.scene == Scenes.BREADBOARD }
    val placed = (session.displayedDraft as? Draft.Placed)?.pieceToTarget.orEmpty()
    val next = build?.let { b -> b.pieces.firstOrNull { it.id == nextPiece(b, placed) } }
    return next?.let { stringResource(Res.string.breadboard_next, it.label.forLanguage(language)) }
}

/**
 * A tap-zone step on the finished breadboard (switching the supply on). A right tap lights the
 * LED first and submits after [LIGHT_UP_MILLIS], so the learner sees the circuit work; a wrong
 * tap is submitted at once and marked.
 */
@Composable
internal fun PowerBench(
    session: PracticeSession,
    step: Step.TapZone,
) {
    var lit by remember(step.id) { mutableStateOf(false) }
    LaunchedEffect(lit) {
        if (lit) {
            delay(LIGHT_UP_MILLIS)
            session.submit(step.id, StepBinding.tapped(step.correctZoneIds.first()))
        }
    }
    BreadboardPowerScene(
        zones = StepItems.tapZones(step.zones),
        onZoneTapped = { zone ->
            if (lit) return@BreadboardPowerScene
            val answer = StepBinding.tapped(zone)
            if (Engine.isCorrect(step, answer)) lit = true else session.submit(step.id, answer)
        },
        modifier = Modifier.fillMaxSize().testTag("step-power"),
        lit = lit,
        marks = session.marks,
        enabled = !lit,
    )
}

/** How long the LED glows before a right power-on tap moves on. */
internal const val LIGHT_UP_MILLIS = 1_500L

/**
 * A tap-sequence step that follows the current, on the kit's board drawing with a legend of the
 * stops. In practice mode the next stop is ringed (never in an exam). A full wrong path starts over
 * on the next tap (see [StepBinding.extendPath]).
 */
@Composable
internal fun TraceBench(
    session: PracticeSession,
    step: Step.TapSequence,
    art: Painter,
    stops: List<TraceStop>,
) {
    val path = (session.displayedDraft as Draft.Path).zoneIds
    val onTrack = path.size < step.correctSequence.size && step.correctSequence.take(path.size) == path
    TraceScene(
        art = art,
        zones = StepItems.tapZones(step.zones),
        stops = stops,
        path = path,
        onZoneTapped = { id ->
            val next = Draft.Path(StepBinding.extendPath(step, path, id))
            session.edit(next)
            StepBinding.answerFor(step, next)?.let { session.submit(step.id, it) }
        },
        modifier = Modifier.fillMaxSize().testTag("step-trace"),
        next = step.correctSequence.getOrNull(path.size).takeIf { session.mode == Mode.Practice && onTrack },
        marks = session.marks,
    )
}

/** A tap sequence: the trace board with its legend when the kit has one, else taps on the step image. */
@Composable
internal fun SequenceBench(
    session: PracticeSession,
    step: Step.TapSequence,
    kit: BundledKit,
    modifier: Modifier,
) {
    val art = kit.stepArt(step)
    val stops = kit.traceStops(step)
    if (art != null && stops != null) {
        TraceBench(session, step, art, stops)
        return
    }
    val path = (session.displayedDraft as Draft.Path).zoneIds
    StepImage(step, kit, modifier, session.marks, TapMode.Sequence, path) { id ->
        val next = Draft.Path(StepBinding.extendPath(step, path, id))
        session.edit(next)
        StepBinding.answerFor(step, next)?.let { session.submit(step.id, it) }
    }
}
