package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_exam
import io.github.me7aben.knack.resources.catalog_practice
import io.github.me7aben.knack.resources.practice_check
import io.github.me7aben.knack.ui.buddy.rememberBuddyState
import io.github.me7aben.knack.ui.feedback.Feedback
import io.github.me7aben.knack.ui.interaction.Checklist
import io.github.me7aben.knack.ui.interaction.Dial
import io.github.me7aben.knack.ui.interaction.DragToTarget
import io.github.me7aben.knack.ui.interaction.HoldGauge
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderList
import io.github.me7aben.knack.ui.interaction.TapMode
import io.github.me7aben.knack.ui.interaction.TapZoneImage
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.theme.BrassButton
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val TENTHS = 10f

/** The language of the device, used to pick the package text ("en" or "es"). */
@Composable
internal fun contentLanguage(): String = Locale.current.language

/**
 * A practice on screen: the step frame from the session's state and, on the bench, the interaction
 * component for the current step. [onFinished] runs once the engine finishes the practice.
 * [feedback] must be the same one the [session] sends its events to, so the buddy reacts to them.
 */
@Composable
fun PracticeScreen(
    session: PracticeSession,
    kit: BundledKit,
    feedback: Feedback,
    muted: Boolean,
    onMuteChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(session.finished) { if (session.finished) onFinished() }
    val step = session.step ?: return
    val language = contentLanguage()
    val buddy by rememberBuddyState(feedback)
    val procedure = session.procedure
    val modeLabel =
        stringResource(
            if (session.mode ==
                Mode.Exam
            ) {
                Res.string.catalog_exam
            } else {
                Res.string.catalog_practice
            },
        )
    val header =
        StepHeader(
            title = step.instruction.forLanguage(language),
            caption = "${procedure.title.forLanguage(language)} · $modeLabel",
            index = session.state.stepIndex,
            total = procedure.steps.size,
            critical = step.critical,
            criticalSteps = procedure.steps.indices.filterTo(mutableSetOf()) { procedure.steps[it].critical },
        )
    PracticeStepFrame(
        header = header,
        buddy = buddy,
        muted = muted,
        actions =
            StepActions(
                onClose = onClose,
                onMuteChange = onMuteChange,
                onHint = if (session.canShowHint) session::showHint else null,
                onRetry = session::retry,
            ),
        modifier = modifier.testTag("practice-${step.id}"),
        notice = noticeFor(session, step, language),
        footer = { StepFooter(session, step, language) },
    ) {
        StepBench(session, step, kit, language)
    }
}

/** The hint once shown, and the check button for the steps that are not answered by a gesture. */
@Composable
private fun StepFooter(
    session: PracticeSession,
    step: Step,
    language: String,
) {
    val hint = step.hint?.takeIf { session.state.hintVisible }
    val needsCheck = !StepBinding.answersOnGesture(step)
    if (hint == null && !needsCheck) return
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        hint?.let { HintCard(it.forLanguage(language), Modifier.fillMaxWidth()) }
        if (needsCheck) {
            BrassButton(
                stringResource(Res.string.practice_check),
                { session.submitDraft(step.id) },
                Modifier.widthIn(min = 240.dp).testTag("step-check"),
                enabled = session.pendingAnswer != null,
            )
        }
    }
}

@Composable
private fun BoxScope.StepBench(
    session: PracticeSession,
    step: Step,
    kit: BundledKit,
    language: String,
) {
    val marks = session.marks
    val centered = Modifier.align(Alignment.Center)
    when (step) {
        is Step.Order -> OrderBench(session, step, kit, language)
        is Step.Checklist -> ChecklistBench(session, step, language)
        is Step.DragToTarget -> DragBench(session, step, language)
        is Step.SetValue ->
            Dial(
                value = (session.draft as Draft.Value).value.toFloat(),
                onValueChange = { session.edit(Draft.Value(it.toDouble())) },
                valueRange = step.min.toFloat()..step.max.toFloat(),
                modifier = centered.widthIn(max = 360.dp).testTag("step-dial"),
                step = step.step.toFloat(),
                mark = marks.values.firstOrNull() ?: Mark.None,
                format = { v -> formatWithUnit(v, step) },
            )
        is Step.Hold ->
            HoldGauge(
                onRelease = { session.submit(step.id, StepBinding.released(it)) },
                window = step.windowStart..step.windowEnd,
                modifier = centered.widthIn(max = 420.dp).testTag("step-hold"),
                fillMillis = step.fillMillis.toInt(),
                mark = marks.values.firstOrNull() ?: Mark.None,
            )
        is Step.TapZone ->
            StepImage(step, kit, centered, marks, TapMode.Single, emptyList()) {
                session.submit(step.id, StepBinding.tapped(it))
            }
        is Step.TapSequence -> {
            val path = (session.draft as Draft.Path).zoneIds
            StepImage(step, kit, centered, marks, TapMode.Sequence, path) { id ->
                val next = Draft.Path(path + id)
                session.edit(next)
                StepBinding.answerFor(step, next)?.let { session.submit(step.id, it) }
            }
        }
    }
}

@Composable
private fun OrderBench(
    session: PracticeSession,
    step: Step.Order,
    kit: BundledKit,
    language: String,
) = OrderList(
    StepItems.orderItems(step, session.draft as Draft.Ordered, language, kit.swatchFor),
    onOrderChanged = { session.edit(Draft.Ordered(it)) },
    modifier = Modifier.fillMaxWidth(),
    marks = session.marks,
)

@Composable
private fun ChecklistBench(
    session: PracticeSession,
    step: Step.Checklist,
    language: String,
) {
    val checked = (session.draft as Draft.Checked).itemIds
    Checklist(
        StepItems.checklistItems(step, language),
        checked = checked,
        onCheckedChange = { id, on -> session.edit(Draft.Checked(if (on) checked + id else checked - id)) },
        modifier = Modifier.fillMaxWidth(),
        marks = session.marks,
    )
}

@Composable
private fun DragBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) {
    val placed = (session.draft as Draft.Placed).pieceToTarget
    DragToTarget(
        pieces = StepItems.dragPieces(step, language),
        targets = StepItems.dropTargets(step, language),
        placement = placed,
        onDrop = { piece, target ->
            session.edit(Draft.Placed(if (target == null) placed - piece else placed + (piece to target)))
        },
        modifier = Modifier.fillMaxWidth(),
        marks = session.marks,
    )
}

/** A tap-zone or tap-sequence step on the kit's drawing; without one, the zones are drawn as outlines. */
@Composable
private fun StepImage(
    step: Step,
    kit: BundledKit,
    modifier: Modifier,
    marks: Map<String, Mark>,
    mode: TapMode,
    path: List<String>,
    onZone: (String) -> Unit,
) {
    val zones =
        when (step) {
            is Step.TapZone -> step.zones
            is Step.TapSequence -> step.zones
            else -> emptyList()
        }
    val art = kit.stepArt(step)
    TapZoneImage(
        painter = art ?: ColorPainter(Color.Transparent),
        zones = StepItems.tapZones(zones),
        onZoneTapped = onZone,
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(
                    art?.intrinsicSize?.let {
                        it.width / it.height
                    } ?: 2f,
                ).testTag("step-image"),
        mode = mode,
        path = path,
        marks = marks,
        showZones = art == null,
    )
}

private fun formatWithUnit(
    value: Float,
    step: Step.SetValue,
): String {
    val number =
        if (step.step >=
            1.0
        ) {
            value.roundToInt().toString()
        } else {
            ((value * TENTHS).roundToInt() / TENTHS).toString()
        }
    return step.unit?.let { "$number $it" } ?: number
}
