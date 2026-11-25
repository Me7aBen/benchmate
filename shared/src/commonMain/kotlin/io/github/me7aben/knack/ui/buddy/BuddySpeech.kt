package io.github.me7aben.knack.ui.buddy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.close_label
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.theme.Bench as BenchSizes

private const val MILLIS_PER_WORD = 250L
private const val MIN_MILLIS = 4_000L
private const val MAX_MILLIS = 12_000L
private const val TICK_MILLIS = 100L
private val Tail = 12.dp
private val Corner = 14.dp
private val MaxWidth = 280.dp

/** About six lines of help text; a longer message scrolls inside the bubble. */
private val MaxHeight = 150.dp
private val CloseSize = 32.dp
private val CrossInset = 11.dp
private const val FADE = 28

/** How long the buddy's message stays: 250 ms per word, between 4 and 12 seconds. */
fun speechMillis(text: String): Long {
    val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
    return (words * MILLIS_PER_WORD).coerceIn(MIN_MILLIS, MAX_MILLIS)
}

/**
 * Whether the buddy's bubble is showing, and how it is held. A touch on the bubble pins it (it stays
 * until closed) and pauses its timer while the finger is down; the ✕, or a touch elsewhere on the
 * step ([dismissOutside]), closes it.
 */
@Stable
class SpeechState {
    var visible by mutableStateOf(false)
        internal set
    var pinned by mutableStateOf(false)
        internal set
    internal var pressed by mutableStateOf(false)
    internal var bounds: Rect? = null

    fun hide() {
        visible = false
        pinned = false
    }

    /** Closes the bubble when a touch lands outside it ([windowPoint] in window coordinates). */
    fun dismissOutside(windowPoint: Offset) {
        if (visible && bounds?.contains(windowPoint) != true) hide()
    }
}

@Composable
fun rememberSpeechState(): SpeechState = remember { SpeechState() }

/**
 * What the buddy says, as a speech bubble with its tail pointing down at the buddy. The whole
 * message shows: the bubble grows upward from where it is placed, and a message
 * longer than about six lines scrolls inside it. It fades in when [message] arrives and out after
 * [speechMillis], unless pinned; a new [key] shows it again, even with the same text. It is
 * announced politely to screen readers. Place it in an overlay: it never takes space from the
 * layout around it.
 */
@Composable
fun BuddySpeech(
    message: String?,
    key: Any?,
    state: SpeechState,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(message, key) {
        if (message == null) {
            state.hide()
            return@LaunchedEffect
        }
        state.pinned = false
        state.visible = true
        var left = speechMillis(message)
        while (state.visible && (state.pinned || left > 0)) {
            delay(TICK_MILLIS)
            if (!state.pinned && !state.pressed) left -= TICK_MILLIS
        }
        state.visible = false
    }
    AnimatedVisibility(state.visible && message != null, modifier, enter = fadeIn(), exit = fadeOut()) {
        SpeechBubble(message.orEmpty(), state)
    }
}

@Composable
private fun SpeechBubble(
    text: String,
    state: SpeechState,
) {
    val bench = KnackTheme.bench
    Box(
        Modifier
            .widthIn(max = MaxWidth)
            .onGloballyPositioned { state.bounds = it.boundsInWindow() }
            .background(bench.paper, SpeechShape)
            .border(BenchSizes.Ink, bench.ink, SpeechShape)
            .pointerInput(state) {
                // Watches touches without taking them, so the text still scrolls.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    state.pinned = true
                    state.pressed = true
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                    state.pressed = false
                }
            }.semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("buddy-speech"),
    ) {
        val scroll = rememberScrollState()
        val paper = bench.paper
        // The text scrolls inside the body of the bubble only: never over the tail or past the border.
        // When more is above or below, that edge fades into the paper so it reads as "keep scrolling".
        Text(
            text,
            style = KnackTheme.type.help,
            color = bench.onPaper,
            modifier =
                Modifier
                    .padding(top = BenchSizes.Ink, bottom = Tail)
                    .heightIn(max = MaxHeight)
                    .clip(RoundedCornerShape(Corner))
                    .drawWithContent {
                        drawContent()
                        if (scroll.canScrollBackward) {
                            val fade = FADE.dp.toPx()
                            drawRect(
                                Brush.verticalGradient(listOf(paper, paper.copy(alpha = 0f)), startY = 0f, endY = fade),
                                size = Size(size.width, fade),
                            )
                        }
                        if (scroll.canScrollForward) {
                            val fade = FADE.dp.toPx()
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(paper.copy(alpha = 0f), paper),
                                    startY = size.height - fade,
                                    endY = size.height,
                                ),
                                topLeft = Offset(0f, size.height - fade),
                            )
                        }
                    }.verticalScroll(scroll)
                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = CloseSize)
                    .testTag("buddy-speech-text"),
        )
        CloseCross(Modifier.align(Alignment.TopEnd)) { state.hide() }
    }
}

/** The small ✕ that closes the bubble. */
@Composable
private fun CloseCross(
    modifier: Modifier,
    onClose: () -> Unit,
) {
    val ink = KnackTheme.bench.onPaperMuted
    val label = stringResource(Res.string.close_label)
    Canvas(
        modifier
            .size(CloseSize)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClose)
            .semantics { this.contentDescription = label }
            .testTag("buddy-speech-close"),
    ) {
        val inset = CrossInset.toPx()
        val stroke = 2.dp.toPx()
        drawLine(ink, Offset(inset, inset), Offset(size.width - inset, size.height - inset), stroke, StrokeCap.Round)
        drawLine(ink, Offset(size.width - inset, inset), Offset(inset, size.height - inset), stroke, StrokeCap.Round)
    }
}

/** A rounded box with a tail under its right end, pointing down at the buddy. */
private object SpeechShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val tail = with(density) { Tail.toPx() }
        val corner = with(density) { Corner.toPx() }
        val body = size.height - tail
        val tailX = size.width - with(density) { TAIL_FROM_RIGHT.dp.toPx() }
        val path =
            Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, body, CornerRadius(corner)))
                moveTo(tailX - tail / 2, body - 1f)
                lineTo(tailX + tail / 3, size.height)
                lineTo(tailX + tail / 2, body - 1f)
                close()
            }
        return Outline.Generic(path)
    }

    private const val TAIL_FROM_RIGHT = 64f
}
