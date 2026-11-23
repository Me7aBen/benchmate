package io.github.me7aben.knack.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.capsule_eyebrow
import io.github.me7aben.knack.resources.capsule_next
import io.github.me7aben.knack.resources.close_label
import io.github.me7aben.knack.resources.recall_eyebrow
import io.github.me7aben.knack.resources.recall_hint
import io.github.me7aben.knack.resources.recall_why
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.BuddyThought
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.markBadge
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.drawCheck
import io.github.me7aben.knack.ui.theme.drawCross
import org.jetbrains.compose.resources.stringResource

/**
 * A capsule card: a short read before practicing (title, two lines of body and a drawing), with
 * progress bars at the top. [index] is 0-based.
 */
@Composable
fun CapsuleScreen(
    index: Int,
    total: Int,
    title: String,
    body: String,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    illustration: (@Composable BoxScope.() -> Unit)? = null,
) {
    val bench = KnackTheme.bench
    LearnFrame(
        onClose,
        modifier,
        progress = index to total,
        button = {
            BrassButton(stringResource(Res.string.capsule_next), onNext, it.fillMaxWidth().testTag("capsule-next"))
        },
        footnote = footnote,
    ) {
        Text(
            stringResource(Res.string.capsule_eyebrow, index + 1, total),
            style = KnackTheme.type.label,
            color = bench.brassButton,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(title, style = KnackTheme.type.title, color = bench.title, modifier = Modifier.padding(top = 4.dp))
        Text(body, style = KnackTheme.type.reading, color = bench.reading, modifier = Modifier.padding(top = 6.dp))
        illustration?.let {
            Box(Modifier.padding(top = 16.dp).fillMaxWidth(), contentAlignment = Alignment.Center, content = it)
        }
    }
}

/**
 * A recall question that closes a capsule: answered from memory, with "why" after the answer. The
 * caller decides which option is right and passes [correctId] once [picked] is set; [thought] is
 * the buddy's idea (e.g. that the question comes back later).
 */
@Composable
fun RecallScreen(
    index: Int,
    total: Int,
    question: String,
    options: List<RecallOption>,
    picked: String?,
    correctId: String?,
    why: String?,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    thought: String? = null,
    onThoughtDismiss: () -> Unit = {},
) {
    val bench = KnackTheme.bench
    LearnFrame(
        onClose,
        modifier,
        heading = stringResource(Res.string.recall_eyebrow, index + 1, total),
        thought = thought,
        onThoughtDismiss = onThoughtDismiss,
    ) {
        Text(question, style = KnackTheme.type.title, color = bench.title, modifier = Modifier.padding(top = 16.dp))
        Text(
            stringResource(Res.string.recall_hint),
            style = KnackTheme.type.reading,
            color = bench.reading,
            modifier = Modifier.padding(top = 6.dp),
        )
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { option -> RecallAnswer(option, picked, correctId, onPick) }
        }
        if (picked != null && why != null) {
            BenchPanel(
                Modifier
                    .padding(top = 16.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("recall-why"),
            ) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(stringResource(Res.string.recall_why) + " ")
                        }
                        append(why)
                    },
                    style = KnackTheme.type.help,
                    color = bench.title,
                )
            }
        }
    }
}

@Composable
private fun RecallAnswer(
    option: RecallOption,
    picked: String?,
    correctId: String?,
    onPick: (String) -> Unit,
) {
    val feedback = KnackTheme.feedback
    val mark =
        when {
            picked == null || correctId == null -> Mark.None
            option.id == correctId -> Mark.Correct
            option.id == picked -> Mark.Wrong
            else -> Mark.None
        }
    PaperCard(
        Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .then(if (mark == Mark.Wrong) Modifier.markBadge(mark) else Modifier)
            .selectable(option.id == picked, enabled = picked == null, role = Role.RadioButton) { onPick(option.id) }
            .testTag("recall-${option.id}"),
        outline =
            when (mark) {
                Mark.Correct -> feedback.correct
                Mark.Wrong -> feedback.mistake
                else -> KnackTheme.bench.ink
            },
    ) {
        Row(
            Modifier.heightIn(min = Bench.ListRowHeight).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(option.label, style = KnackTheme.type.bodyBold, modifier = Modifier.weight(1f))
            if (mark == Mark.Correct) {
                Canvas(Modifier.size(18.dp)) { drawCheck(CorrectInk) }
            }
        }
    }
}

private val CorrectInk = Color(0xFF1E7A46)

/**
 * Close button with an optional centered heading or progress bars, then the content. A bottom
 * [button] sits left of the buddy, with [footnote] above it and [thought] rising from the buddy.
 */
@Composable
private fun LearnFrame(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    heading: String? = null,
    progress: Pair<Int, Int>? = null,
    button: (@Composable (Modifier) -> Unit)? = null,
    footnote: String? = null,
    thought: String? = null,
    onThoughtDismiss: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = Bench.Gutter, end = Bench.Gutter, top = Bench.Gutter, bottom = BottomClearance),
        ) {
            LearnBar(onClose, heading, progress)
            content()
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .safeContentPadding()
                .padding(start = Bench.Gutter, end = Bench.BuddyLane + Bench.Gutter, bottom = Bench.ButtonBottom),
            verticalArrangement = Arrangement.spacedBy(40.dp),
        ) {
            footnote?.let { Text(it, style = KnackTheme.type.help, color = bench.help) }
            button?.invoke(Modifier)
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .safeContentPadding()
                .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom),
            horizontalAlignment = Alignment.End,
        ) {
            thought?.let { BuddyThought(it, onThoughtDismiss, Modifier.padding(end = 12.dp)) }
            BenchBuddy(BuddyState(), Modifier.size(LearnBuddy), belly = null)
        }
    }
}

private val BottomClearance = 160.dp
private val LearnBuddy = 124.dp

@Composable
private fun LearnBar(
    onClose: () -> Unit,
    heading: String?,
    progress: Pair<Int, Int>?,
) {
    val bench = KnackTheme.bench
    Row(Modifier.height(Bench.BarHeight), verticalAlignment = Alignment.CenterVertically) {
        RoundBenchButton(onClose, stringResource(Res.string.close_label)) { drawCross(it) }
        heading?.let {
            Text(
                it,
                style = KnackTheme.type.bodyBold,
                color = bench.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(Bench.BarHeight))
        }
        progress?.let { (index, total) ->
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                repeat(total) { i ->
                    Box(
                        Modifier
                            .size(width = 60.dp, height = 6.dp)
                            .background(
                                if (i <= index) bench.brassButton else bench.title.copy(alpha = 0.22f),
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.size(Bench.BarHeight))
        }
    }
}
