package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.App
import io.github.me7aben.knack.model.ValidationError
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.nav.KitNotices
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertNotEquals

/** Clicks through the whole flow in the real app: catalog → practice or exam → result → back. */
@OptIn(ExperimentalTestApi::class)
class PracticeFlowTest {
    private val kit = "kit-rj45-t568b"
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    /** Saves the screen as it is now, for reviewing the flow without running the app. */
    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists(tag) }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** The Practice (first) or Exam (second) button of the RJ45 card. */
    private fun ComposeUiTest.kitButton(index: Int): SemanticsNodeInteraction =
        onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(kit)))[index]

    private fun ComposeUiTest.titleText(): String =
        onNodeWithTag("step-title").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()

    private fun ComposeUiTest.check() = onNodeWithTag("step-check").performClick()

    private fun ComposeUiTest.onStep(
        id: String,
        capture: String? = null,
    ) {
        waitForTag("practice-$id")
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        capture?.let { save(it) }
    }

    /** Taps the bent contact (pin 6) on the plug drawing. */
    private fun ComposeUiTest.tapBentContact() =
        onNodeWithTag("step-image").performTouchInput { click(percentOffset(PIN6_X, PIN_Y)) }

    /** Presses the crimp button and lets go after [millis]. */
    private fun ComposeUiTest.hold(millis: Long) {
        val button = onNodeWithTag("step-hold")
        button.performTouchInput { down(Offset(width / 2f, height - HOLD_BUTTON_HALF.toPx())) }
        mainClock.advanceTimeBy(millis)
        button.performTouchInput { up() }
    }

    @Test
    fun examFromCatalogToResultAndBack() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            save("flow-01-catalog.png")
            kitButton(EXAM).performClick()

            onStep("gather", "flow-02-exam-gather.png")
            onNodeWithTag("step-hint").assertDoesNotExist()
            check()
            onStep("strip-jacket", "flow-03-exam-strip.png")
            check()
            onStep("t568b-order", "flow-04-exam-order.png")
            check()
            onStep("trim-wires", "flow-05-exam-trim.png")
            check()
            onStep("inspect-plug", "flow-06-exam-inspect.png")
            tapBentContact()
            onStep("crimp", "flow-07-exam-crimp.png")
            hold(CRIMP_MILLIS)
            onStep("verify", "flow-08-exam-verify.png")
            check()

            waitForTag("result")
            save("flow-09-result.png")
            onNodeWithTag("result-tag").assertIsDisplayed()
            onNodeWithTag("result-step-7").assertExists()
            onNodeWithTag("result-again").performClick()
            onStep("gather")
            onNodeWithTag("step-close").performClick()
            waitForTag(kit)
        }

    @Test
    fun practiceShowsTheHintAndStaysOnAWrongStep() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(PRACTICE).performClick()

            onStep("gather")
            val instruction = titleText()
            onNodeWithTag("step-hint").performClick()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("step-hint").assertDoesNotExist()
            save("flow-10-practice-hint.png")
            check()
            onStep("gather", "flow-11-practice-mistake.png")
            assertNotEquals(instruction, titleText(), "the title turns into what went wrong")

            onNodeWithTag("step-close").performClick()
            waitForTag(kit)
        }

    @Test
    fun theGradeScaleIsASetting() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            onNodeWithTag("nav-Settings").performClick()
            onNodeWithTag("settings-grade-scale").assertIsDisplayed()
            save("flow-12-settings-grade-scale.png")
        }

    @Test
    fun aBrokenKitShowsItsErrors() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val broken =
                KitState.Broken(
                    BundledKits.rj45,
                    listOf(ValidationError("crimp", "fillMillis must be positive")),
                )
            setContent {
                KnackTheme {
                    CatalogScreen(emptyList(), {}, {}, {}, notice = { KitNotices(listOf(broken)) })
                }
            }
            onNodeWithTag("kit-broken").assertIsDisplayed()
            save("flow-13-kit-broken.png")
        }

    private companion object {
        const val WIDTH = 420
        const val HEIGHT = 900
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 800L
        const val PRACTICE = 0
        const val EXAM = 1
        const val CRIMP_MILLIS = 1_900L
        const val PIN6_X = 0.64f
        const val PIN_Y = 0.36f
        val HOLD_BUTTON_HALF = 48.dp
    }
}
