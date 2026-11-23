package io.github.me7aben.knack.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.close_label
import io.github.me7aben.knack.resources.critical_label
import io.github.me7aben.knack.resources.critical_paused
import io.github.me7aben.knack.resources.do_this
import io.github.me7aben.knack.resources.hint_direction
import io.github.me7aben.knack.resources.hint_focus
import io.github.me7aben.knack.resources.hint_label
import io.github.me7aben.knack.resources.hint_rule
import io.github.me7aben.knack.resources.hint_show
import io.github.me7aben.knack.resources.mute_label
import io.github.me7aben.knack.resources.step_counter
import io.github.me7aben.knack.resources.try_again
import io.github.me7aben.knack.resources.unmute_label
import io.github.me7aben.knack.resources.what_happened
import io.github.me7aben.knack.resources.why_it_matters
import io.github.me7aben.knack.ui.buddy.BellyGlyph
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.BuddyThought
import io.github.me7aben.knack.ui.buddy.bellyFor
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CriticalBadge
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.HintButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.StepBeads
import io.github.me7aben.knack.ui.theme.drawCross
import io.github.me7aben.knack.ui.theme.drawSpeaker
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the top of a step says. [index] is 0-based; [criticalSteps] are 0-based indexes too. */
@Immutable
data class StepHeader(
    val title: String,
    val caption: String,
    val index: Int,
    val total: Int,
    val critical: Boolean = false,
    val criticalSteps: Set<Int> = emptySet(),
)

/**
 * What the frame shows over the step after a verdict. Every message says what happened and what to
 * do; a critical one also says why it matters, and pauses the bench until the learner retries.
 */
sealed interface StepNotice {
    data object None : StepNotice

    /** A common mistake: the title becomes [what], the caption [doThis], with a warning triangle. */
    data class Mistake(
        val what: String,
        val doThis: String,
    ) : StepNotice

    /** A critical mistake: the bench is replaced by the explanation and a retry button. */
    data class Critical(
        val title: String,
        val what: String,
        val why: String,
        val doThis: String,
    ) : StepNotice
}

/** An idea from the buddy, shown in its thought bubble (at most 60 characters). */
@Immutable
data class Thought(
    val text: String,
    val actionLabel: String? = null,
)

/** How much a hint gives away, from a nudge to the answer. */
enum class HintRung(
    internal val label: StringResource,
) {
    Direction(Res.string.hint_direction),
    Focus(Res.string.hint_focus),
    Rule(Res.string.hint_rule),
    Show(Res.string.hint_show),
}

/** Callbacks of the frame, grouped so call sites stay readable. */
@Immutable
data class StepActions(
    val onClose: () -> Unit,
    val onMuteChange: (Boolean) -> Unit,
    /** Null hides the hint button (exam mode, or no hint before the first try). */
    val onHint: (() -> Unit)? = null,
    val onRetry: () -> Unit = {},
    val onThoughtDismiss: () -> Unit = {},
)

/**
 * The shared frame of a practice step, laid on the cutting mat: the top strip (close, step beads,
 * sound), the instruction in 28 sp with its caption, the bench area where the interaction lives,
 * the hint button bottom-left and the buddy bottom-right with its idea bubble.
 *
 * [notice] switches the frame to the mistake or critical state; [footer] goes under the bench (e.g.
 * a hint card or the button that hands off to the result). Stateless: the caller drives everything
 * from the engine's events.
 */
@Composable
fun PracticeStepFrame(
    header: StepHeader,
    buddy: BuddyState,
    muted: Boolean,
    actions: StepActions,
    modifier: Modifier = Modifier,
    notice: StepNotice = StepNotice.None,
    thought: Thought? = null,
    belly: BellyGlyph? = bellyFor(buddy),
    gaze: Offset? = null,
    footer: (@Composable () -> Unit)? = null,
    bench: @Composable BoxScope.() -> Unit,
) {
    val critical = notice as? StepNotice.Critical
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .padding(start = Bench.Gutter, end = Bench.Gutter, top = Bench.Gutter, bottom = BottomClearance),
        ) {
            TopStrip(header, muted, actions)
            AnimatedContent(notice, transitionSpec = { fadeIn() togetherWith fadeOut() }) { current ->
                Instruction(header, current)
            }
            Box(
                Modifier
                    .padding(top = BenchGap)
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("step-bench"),
            ) {
                if (critical != null) CriticalExplanation(critical) else bench()
            }
            footer?.let {
                Box(Modifier.padding(top = BenchGap)) { it() }
            }
        }
        StepCorners(critical != null, buddy, actions, thought, belly, gaze)
    }
}

/** Room kept under the bench for the hint coin and the character. */
private val BottomClearance = 104.dp
private val BenchGap = 16.dp

@Composable
private fun TopStrip(
    header: StepHeader,
    muted: Boolean,
    actions: StepActions,
) {
    val title = KnackTheme.bench.title
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundBenchButton(actions.onClose, stringResource(Res.string.close_label), Modifier.testTag("step-close")) {
            drawCross(it)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            StepBeads(
                header.total,
                header.index,
                Modifier.testTag("step-beads"),
                critical = header.criticalSteps,
                contentDescription = stringResource(Res.string.step_counter, header.index + 1, header.total),
            )
        }
        RoundBenchButton(
            { actions.onMuteChange(!muted) },
            stringResource(if (muted) Res.string.unmute_label else Res.string.mute_label),
            Modifier.testTag("step-mute"),
        ) { drawSpeaker(title, muted) }
    }
}

@Composable
private fun Instruction(
    header: StepHeader,
    notice: StepNotice,
) {
    val bench = KnackTheme.bench
    Column(Modifier.padding(top = Bench.TitleGap)) {
        NoticeBadge(header, notice)
        val title =
            when (notice) {
                StepNotice.None -> header.title
                is StepNotice.Mistake -> notice.what
                is StepNotice.Critical -> notice.title
            }
        Text(
            title,
            style = KnackTheme.type.title,
            color = bench.title,
            modifier = Modifier.testTag("step-title"),
        )
        val caption =
            when (notice) {
                StepNotice.None -> header.caption
                is StepNotice.Mistake -> notice.doThis
                is StepNotice.Critical -> null
            }
        caption?.let {
            Text(
                it,
                style = KnackTheme.type.caption,
                color = bench.help,
                modifier = Modifier.padding(top = 4.dp).testTag("step-caption"),
            )
        }
    }
}

/** A critical mistake in practice stops the bench: what happened, why it matters, what to do. */
@Composable
private fun CriticalExplanation(notice: StepNotice.Critical) {
    BenchPanel(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Explained(stringResource(Res.string.what_happened), notice.what)
            Explained(stringResource(Res.string.why_it_matters), notice.why)
            Explained(stringResource(Res.string.do_this), notice.doThis)
        }
    }
}

@Composable
private fun Explained(
    label: String,
    text: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = KnackTheme.type.label, color = KnackTheme.bench.help)
        Text(text, style = KnackTheme.type.reading, color = KnackTheme.bench.title)
    }
}

/** The bottom corners: the hint coin (or, while paused, the retry button) and the buddy with its thought. */
@Composable
private fun BoxScope.StepCorners(
    critical: Boolean,
    buddy: BuddyState,
    actions: StepActions,
    thought: Thought?,
    belly: BellyGlyph?,
    gaze: Offset?,
) {
    // While a critical mistake pauses the bench, the only way on is to retry.
    if (critical) {
        BrassButton(
            stringResource(Res.string.try_again),
            actions.onRetry,
            Modifier
                .align(Alignment.BottomStart)
                .safeContentPadding()
                .padding(start = Bench.Gutter, end = Bench.BuddyLane + Bench.Gutter, bottom = Bench.ButtonBottom)
                .fillMaxWidth()
                .testTag("step-retry"),
        )
    } else {
        actions.onHint?.let {
            HintButton(
                stringResource(Res.string.hint_label),
                it,
                Modifier
                    .align(Alignment.BottomStart)
                    .safeContentPadding()
                    .padding(start = Bench.Gutter, bottom = Bench.HintBottom)
                    .testTag("step-hint"),
            )
        }
    }
    Column(
        Modifier
            .align(Alignment.BottomEnd)
            .safeContentPadding()
            .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom),
        horizontalAlignment = Alignment.End,
    ) {
        AnimatedVisibility(thought != null) {
            thought?.let {
                BuddyThought(
                    it.text,
                    actions.onThoughtDismiss,
                    actionLabel = it.actionLabel,
                    modifier = Modifier.padding(end = Bench.Gutter - Bench.BuddyEnd),
                )
            }
        }
        BenchBuddy(buddy, Modifier.size(Bench.BuddySize).testTag("step-buddy"), belly = belly, gaze = gaze)
    }
}

/** The red badge above the title: on a critical step, and louder while a critical mistake pauses it. */
@Composable
private fun NoticeBadge(
    header: StepHeader,
    notice: StepNotice,
) {
    val text =
        when {
            notice is StepNotice.Critical -> stringResource(Res.string.critical_paused)
            header.critical && notice == StepNotice.None -> stringResource(Res.string.critical_label)
            else -> return
        }
    val tag = if (notice is StepNotice.Critical) Modifier.testTag("step-critical-paused") else Modifier
    CriticalBadge(text, tag)
    Spacer(Modifier.height(12.dp))
}
