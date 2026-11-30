package io.github.me7aben.knack.ui.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawCheck
import io.github.me7aben.knack.ui.theme.drawShield
import io.github.me7aben.knack.ui.theme.drawWarningTriangle
import io.github.me7aben.knack.ui.theme.prefersReducedMotion

private val PanelCorner = 24.dp
private val IconSize = 26.dp
private val BuddySize = 88.dp
private val PanelTop = 18.dp
private const val ICON_SIDE = 0.9f
private const val SHORT_TITLE = 18
private const val RING_WIDTH = 0.1f
private const val DOT_RADIUS = 0.14f

/** The look of a feedback panel: which tone, and what it says. */
enum class PanelTone { Correct, Mistake, Critical, Neutral, Done }

/**
 * What a feedback panel says: a short [title], an optional [body], the button's [action] and an
 * optional [badge] over the body (where a coach hint was written).
 */
@Immutable
data class PanelText(
    val tone: PanelTone,
    val title: String,
    val body: String?,
    val action: String?,
    val badge: String? = null,
)

/**
 * The panel that slides up over the bottom of a step after an answer (or fades in, with reduced
 * motion): a tinted card, as tall as its content, with the buddy big on the left reacting to the
 * answer, the title with a small status icon next to it, the explanation below at full width, and
 * one large button, the only way on. With [PanelText.action] null it has no button (the closing "kit
 * completed"). Of [windowInsets] it keeps only the bottom and the sides.
 */
@Composable
fun FeedbackPanel(
    text: PanelText?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
) {
    val reduced = prefersReducedMotion()
    AnimatedVisibility(
        text != null,
        modifier.fillMaxWidth(),
        enter = if (reduced) fadeIn() else slideInVertically { it } + fadeIn(),
        exit = if (reduced) fadeOut() else slideOutVertically { it } + fadeOut(),
    ) {
        text?.let { PanelCard(it, onAction, windowInsets) }
    }
}

@Composable
private fun PanelCard(
    text: PanelText,
    onAction: () -> Unit,
    windowInsets: WindowInsets,
) {
    val colors = toneColors(text.tone)
    val shape = RoundedCornerShape(topStart = PanelCorner, topEnd = PanelCorner)
    Column(
        Modifier
            .fillMaxWidth()
            .testTag("feedback-panel")
            .background(colors.fill, shape)
            .border(Bench.Ink, KnackTheme.bench.ink, shape)
            // Only the home indicator and the sides: the panel hugs the bottom, so the status bar
            // and notch inset on top would just leave an empty band above the buddy.
            .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = Bench.Gutter, end = Bench.Gutter, top = PanelTop, bottom = Bench.Gutter)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The buddy is big and on the left; the title, with a small status icon, sits next to it.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BenchBuddy(buddyFor(text.tone), Modifier.size(BuddySize).testTag("feedback-buddy"), belly = null)
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToneIcon(text.tone, colors.accent)
                // A short title ("Well done!") is big; a longer one, like a mistake, steps down to the
                // body size so it stays within two lines next to the buddy on a small phone.
                Text(
                    text.title,
                    style = if (text.title.length <= SHORT_TITLE) KnackTheme.type.title else KnackTheme.type.bodyBold,
                    color = colors.text,
                    modifier = Modifier.testTag("feedback-title"),
                )
            }
        }
        text.badge?.let {
            Text(
                it,
                style = KnackTheme.type.help,
                color = colors.accent,
                modifier = Modifier.testTag("feedback-badge"),
            )
        }
        text.body?.let {
            Text(
                it,
                style = KnackTheme.type.help,
                color = colors.text,
                modifier = Modifier.fillMaxWidth().testTag("feedback-body"),
            )
        }
        text.action?.let {
            BrassButton(
                it,
                onAction,
                Modifier.fillMaxWidth().heightIn(min = Bench.ButtonHeight).testTag("feedback-continue"),
            )
        }
    }
}

/** The buddy's reaction to the panel: happy when right, worried after a mistake, alarmed after a critical one. */
private fun buddyFor(tone: PanelTone): BuddyState =
    when (tone) {
        PanelTone.Correct -> BuddyState(Mood.Happy)
        PanelTone.Done -> BuddyState(Mood.Celebrating)
        PanelTone.Mistake -> BuddyState(Mood.Worried)
        PanelTone.Critical -> BuddyState(Mood.Worried, alarmed = true)
        PanelTone.Neutral -> BuddyState(Mood.Calm)
    }

private class ToneColors(
    val fill: Color,
    val accent: Color,
    val text: Color,
)

@Composable
private fun toneColors(tone: PanelTone): ToneColors {
    val feedback = KnackTheme.feedback
    val bench = KnackTheme.bench
    return when (tone) {
        PanelTone.Correct, PanelTone.Done ->
            ToneColors(
                feedback.correctContainer,
                feedback.correct,
                feedback.onCorrectContainer,
            )
        PanelTone.Mistake -> ToneColors(bench.paper, feedback.mistake, bench.onPaper)
        PanelTone.Critical -> ToneColors(feedback.criticalContainer, feedback.critical, feedback.onCriticalContainer)
        PanelTone.Neutral -> ToneColors(bench.paper, bench.onPaperMuted, bench.onPaper)
    }
}

@Composable
private fun ToneIcon(
    tone: PanelTone,
    accent: Color,
) {
    val bench = KnackTheme.bench
    Canvas(Modifier.size(IconSize).testTag("feedback-${tone.name.lowercase()}")) {
        when (tone) {
            PanelTone.Correct, PanelTone.Done -> {
                drawCircle(accent)
                drawCheck(Color.White)
            }
            // Saved, not judged: a ring with a dot, nothing that reads as right or wrong.
            PanelTone.Neutral -> {
                drawCircle(accent, style = Stroke(size.minDimension * RING_WIDTH))
                drawCircle(accent, size.minDimension * DOT_RADIUS)
            }
            PanelTone.Mistake ->
                drawWarningTriangle(
                    Offset(size.width / 2, size.height / 2),
                    size.minDimension * ICON_SIDE,
                    accent,
                    bench.ink,
                )
            PanelTone.Critical -> drawShield(accent, Color.White)
        }
    }
}
