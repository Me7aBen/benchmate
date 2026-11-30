package io.github.me7aben.knack.ui.authoring

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.authoring.AuthoredProcedure
import io.github.me7aben.knack.authoring.DraftMapper
import io.github.me7aben.knack.authoring.LocalShortWriter
import io.github.me7aben.knack.authoring.Polished
import io.github.me7aben.knack.authoring.Polisher
import io.github.me7aben.knack.authoring.ProcedureAuthor
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.author_close
import io.github.me7aben.knack.resources.author_cloud_note
import io.github.me7aben.knack.resources.author_critical
import io.github.me7aben.knack.resources.author_dropped
import io.github.me7aben.knack.resources.author_errors
import io.github.me7aben.knack.resources.author_failed
import io.github.me7aben.knack.resources.author_generate
import io.github.me7aben.knack.resources.author_generating
import io.github.me7aben.knack.resources.author_intro
import io.github.me7aben.knack.resources.author_paste_label
import io.github.me7aben.knack.resources.author_polish
import io.github.me7aben.knack.resources.author_polished
import io.github.me7aben.knack.resources.author_polishing
import io.github.me7aben.knack.resources.author_practice
import io.github.me7aben.knack.resources.author_start_over
import io.github.me7aben.knack.resources.author_title
import io.github.me7aben.knack.resources.author_type_checklist
import io.github.me7aben.knack.resources.author_type_hold
import io.github.me7aben.knack.resources.author_type_order
import io.github.me7aben.knack.resources.author_type_value
import io.github.me7aben.knack.ui.practice.contentLanguage
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.random.Random

/**
 * The teacher pastes a manual, the [author] model writes a draft, and the screen shows every step
 * with its type, the validator's problems and what was left out. A valid draft can be practiced at
 * once with [onPractice].
 */
@Composable
fun AuthoringScreen(
    author: ProcedureAuthor,
    onPractice: (Procedure) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var manual by remember { mutableStateOf("") }
    var phase by remember { mutableStateOf<AuthoringPhase>(AuthoringPhase.Editing) }
    val generate: () -> Unit = {
        phase = AuthoringPhase.Generating
        scope.launch {
            phase =
                try {
                    AuthoringPhase.Done(
                        DraftMapper.map(author.draft(manual), "authored-${Random.nextInt(1_000_000)}", source = manual),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    println("Authoring failed: ${e.message}")
                    AuthoringPhase.Failed
                }
        }
    }
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(Bench.Gutter)
                .widthIn(max = 900.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row {
                Text(
                    stringResource(Res.string.author_title),
                    style = KnackTheme.type.title,
                    color = KnackTheme.bench.title,
                    modifier = Modifier.weight(1f),
                )
                BenchOutlinedButton(stringResource(Res.string.author_close), onClose)
            }
            when (val current = phase) {
                AuthoringPhase.Editing, AuthoringPhase.Failed ->
                    ManualInput(manual, { manual = it }, generate, failed = current == AuthoringPhase.Failed)
                AuthoringPhase.Generating -> Note(stringResource(Res.string.author_generating))
                is AuthoringPhase.Done ->
                    Review(
                        current.result,
                        manual,
                        onPolished = { phase = AuthoringPhase.Done(current.result.copy(procedure = it)) },
                        onPractice = { onPractice(current.result.procedure) },
                        onStartOver = { phase = AuthoringPhase.Editing },
                    )
            }
        }
    }
}

@Composable
private fun ManualInput(
    manual: String,
    onChange: (String) -> Unit,
    onGenerate: () -> Unit,
    failed: Boolean,
) {
    val bench = KnackTheme.bench
    Note(stringResource(Res.string.author_intro))
    OutlinedTextField(
        value = manual,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.author_paste_label), style = KnackTheme.type.smallBold) },
        textStyle = KnackTheme.type.body,
        shape = RoundedCornerShape(12.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = bench.onPaper,
                unfocusedTextColor = bench.onPaper,
                focusedContainerColor = bench.paper,
                unfocusedContainerColor = bench.paper,
                focusedBorderColor = bench.brass,
                unfocusedBorderColor = bench.ink,
                focusedLabelColor = bench.onPaper,
                unfocusedLabelColor = bench.onPaperMuted,
                cursorColor = bench.ink,
            ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp).testTag("author-manual"),
    )
    if (failed) Note(stringResource(Res.string.author_failed))
    BrassButton(
        stringResource(Res.string.author_generate),
        onGenerate,
        Modifier.fillMaxWidth().heightIn(min = Bench.ButtonHeight).testTag("author-generate"),
        enabled = manual.isNotBlank(),
    )
}

/** The review of a draft, with the on-device polish pass kept for as long as this draft is on screen. */
@Composable
private fun Review(
    result: AuthoredProcedure,
    manual: String,
    onPolished: (Procedure) -> Unit,
    onPractice: () -> Unit,
    onStartOver: () -> Unit,
) {
    val writer = LocalShortWriter.current
    val scope = rememberCoroutineScope()
    var polishing by remember(result.procedure.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var polished by remember(result.procedure.id) { mutableStateOf<Polished?>(null) }
    val start: (() -> Unit)? =
        writer?.takeIf { polishing == null && polished == null }?.let { model ->
            {
                polishing = 0 to 0
                scope.launch {
                    val done = Polisher(model, manual).polish(result.procedure) { n, total -> polishing = n to total }
                    polished = done
                    polishing = null
                    onPolished(done.procedure)
                }
            }
        }
    DraftReview(result, onPractice, onStartOver, PolishState(start, polishing, polished))
}

/** The on-device polish pass: how to start it, its progress, and what it did. */
private class PolishState(
    val start: (() -> Unit)?,
    val progress: Pair<Int, Int>?,
    val done: Polished?,
)

@Composable
private fun DraftReview(
    result: AuthoredProcedure,
    onPractice: () -> Unit,
    onStartOver: () -> Unit,
    polish: PolishState,
) {
    val language = contentLanguage()
    val bench = KnackTheme.bench
    val procedure = result.procedure
    Text(procedure.title.forLanguage(language), style = KnackTheme.type.bar, color = bench.title)
    Note(procedure.summary.forLanguage(language))
    Note(stringResource(Res.string.author_cloud_note))
    procedure.steps.forEachIndexed { index, step -> StepCard(index + 1, step, language) }
    if (result.dropped.isNotEmpty()) Note(stringResource(Res.string.author_dropped, result.dropped.joinToString("; ")))
    if (!result.valid) {
        Note(stringResource(Res.string.author_errors))
        result.errors.forEach { Note("• ${it.stepId?.let { id -> "$id: " }.orEmpty()}${it.message}") }
    }
    polish.progress?.let { (done, total) -> Note(stringResource(Res.string.author_polishing, done, total)) }
    polish.done?.let { Note(stringResource(Res.string.author_polished, it.onDevice, it.inCloud)) }
    polish.start?.let {
        BenchOutlinedButton(
            stringResource(Res.string.author_polish),
            it,
            Modifier.fillMaxWidth().testTag("author-polish"),
        )
    }
    if (result.valid) {
        BrassButton(
            stringResource(Res.string.author_practice),
            onPractice,
            Modifier.fillMaxWidth().heightIn(min = Bench.ButtonHeight).testTag("author-practice"),
        )
    }
    BenchOutlinedButton(stringResource(Res.string.author_start_over), onStartOver, Modifier.fillMaxWidth())
}

@Composable
private fun StepCard(
    number: Int,
    step: Step,
    language: String,
) {
    val bench = KnackTheme.bench
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(bench.paper, shape)
            .border(Bench.Ink, bench.ink, shape)
            .padding(16.dp)
            .testTag("author-step-$number"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val type = stringResource(typeLabel(step))
        val critical = if (step.critical) " · ${stringResource(Res.string.author_critical)}" else ""
        Text("$number · $type$critical", style = KnackTheme.type.smallBold, color = bench.onPaperMuted)
        Text(step.instruction.forLanguage(language), style = KnackTheme.type.bodyBold, color = bench.onPaper)
        details(step, language)?.let { Text(it, style = KnackTheme.type.small, color = bench.onPaper) }
        step.hint?.let {
            Text(
                "💡 ${it.forLanguage(language)}",
                style = KnackTheme.type.small,
                color = bench.onPaperMuted,
            )
        }
    }
}

private fun typeLabel(step: Step): StringResource =
    when (step) {
        is Step.Order -> Res.string.author_type_order
        is Step.SetValue -> Res.string.author_type_value
        is Step.Hold -> Res.string.author_type_hold
        else -> Res.string.author_type_checklist
    }

/** What the step asks for, in one line: the items in the right order, the items to check, the value. */
private fun details(
    step: Step,
    language: String,
): String? =
    when (step) {
        // One item per line, with why it goes there when the polish pass wrote it.
        is Step.Order ->
            step.correctOrder
                .mapNotNull { id -> step.items.firstOrNull { it.id == id } }
                .joinToString("\n") { item ->
                    val why =
                        item.explain
                            ?.forLanguage(language)
                            ?.let { "\n   $it" }
                            .orEmpty()
                    "→ ${item.label.forLanguage(language)}$why"
                }
        is Step.Checklist -> step.items.joinToString(" · ") { it.label.forLanguage(language) }
        is Step.SetValue -> "${step.target} ± ${step.tolerance} ${step.unit.orEmpty()} (${step.min}–${step.max})"
        is Step.Hold -> "≈ ${holdSeconds(step)} s"
        else -> null
    }

/** The time to release a hold step, in seconds with one decimal: the middle of its window. */
private fun holdSeconds(step: Step.Hold): String {
    val tenths = ((step.windowStart + step.windowEnd) / 2 * step.fillMillis / MILLIS_PER_TENTH).toInt()
    return "${tenths / TENTHS}.${tenths % TENTHS}"
}

private const val MILLIS_PER_TENTH = 100
private const val TENTHS = 10

@Composable
private fun Note(text: String) {
    Text(text, style = KnackTheme.type.help, color = KnackTheme.bench.help)
}
