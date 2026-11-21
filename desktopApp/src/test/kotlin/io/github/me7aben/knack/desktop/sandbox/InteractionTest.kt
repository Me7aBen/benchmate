package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.interaction.Checklist
import io.github.me7aben.knack.ui.interaction.ChecklistItem
import io.github.me7aben.knack.ui.interaction.Dial
import io.github.me7aben.knack.ui.interaction.DragPiece
import io.github.me7aben.knack.ui.interaction.DragToTarget
import io.github.me7aben.knack.ui.interaction.DropTarget
import io.github.me7aben.knack.ui.interaction.HoldGauge
import io.github.me7aben.knack.ui.interaction.ValueSlider
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The #12–#14 components and the feedback layer, driven with real pointer input. */
@OptIn(ExperimentalTestApi::class)
class InteractionTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }
    private val pieces = listOf(DragPiece("a", "Shiny fillet"), DragPiece("b", "Grainy"), DragPiece("c", "Joined pads"))
    private val bins = listOf(DropTarget("good", "Good"), DropTarget("cold", "Cold joint"))

    /** Drags [this] node so its center ends on the center of [target]. */
    private fun ComposeUiTest.dragOnto(
        node: SemanticsNodeInteraction,
        target: SemanticsNodeInteraction,
    ) {
        val from = node.fetchSemanticsNode().boundsInRoot.center
        val to = target.fetchSemanticsNode().boundsInRoot.center
        node.performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy((to - from) / DRAG_STEPS.toFloat()) }
            up()
        }
        waitForIdle()
    }

    @Test
    fun dragToTargetReportsTheBinAPieceWasDroppedOn() =
        runComposeUiTest {
            var dropped: Pair<String, String?>? = null
            setContent {
                KnackTheme {
                    DragToTarget(pieces, bins, emptyMap(), onDrop = {
                        p,
                        t,
                        ->
                        dropped = p to t
                    }, modifier = Modifier.width(500.dp))
                }
            }
            dragOnto(onNodeWithText("Grainy"), onNodeWithText("Cold joint"))
            assertEquals("b" to "cold", dropped)
        }

    @Test
    fun dragToTargetSendsAPlacedPieceBackToTheTray() =
        runComposeUiTest {
            var dropped: Pair<String, String?>? = null
            setContent {
                KnackTheme {
                    DragToTarget(pieces, bins, mapOf("b" to "cold"), onDrop = {
                        p,
                        t,
                        ->
                        dropped = p to t
                    }, modifier = Modifier.width(500.dp))
                }
            }
            dragOnto(onNodeWithText("Grainy"), onNodeWithText("Shiny fillet"))
            assertEquals("b" to null, dropped)
        }

    @Test
    fun dialFollowsTheDragAroundItsCenter() =
        runComposeUiTest {
            var value = 0f
            var finished = false
            setContent {
                KnackTheme {
                    Dial(value, { value = it }, 0f..10f, step = 0.5f, onValueChangeFinished = { finished = true })
                }
            }
            onRoot().performTouchInput {
                down(Offset(width * 0.1f, height * 0.5f)) // left side
                moveTo(Offset(width * 0.3f, height * 0.15f))
                moveTo(Offset(width * 0.5f, height * 0.05f)) // top
                up()
            }
            waitForIdle()
            assertEquals(5f, value, "top of the dial is the middle of the range")
            assertTrue(finished)
        }

    @Test
    fun sliderReportsSteppedValues() =
        runComposeUiTest {
            var value = 0f
            setContent {
                KnackTheme {
                    ValueSlider(value, { value = it }, 0f..30f, step = 0.5f, modifier = Modifier.width(400.dp))
                }
            }
            onRoot().performTouchInput { click(Offset(width * 0.4f, bottom - 20f)) }
            waitForIdle()
            assertTrue(value in 10f..14f, "value was $value")
            assertEquals(0f, value % 0.5f, "value $value is not on a 0.5 step")
        }

    @Test
    fun holdReportsHowFullTheGaugeWasOnRelease() =
        runComposeUiTest {
            var released: Float? = null
            setContent {
                KnackTheme {
                    HoldGauge(
                        onRelease = { released = it },
                        window = 0.7f..0.9f,
                        fillMillis = 1000,
                        label = "Hold",
                    )
                }
            }
            onNodeWithText("Hold").performTouchInput {
                down(center)
                advanceEventTime(800)
                up()
            }
            waitForIdle()
            val progress = assertNotNull(released)
            assertEquals(0.8f, progress, absoluteTolerance = 0.1f)
        }

    @Test
    fun checklistReportsEachToggle() =
        runComposeUiTest {
            val changes = mutableListOf<Pair<String, Boolean>>()
            setContent {
                KnackTheme {
                    Checklist(
                        listOf(ChecklistItem("cut", "Cable cut square")),
                        checked = emptySet(),
                        onCheckedChange = { id, now -> changes += id to now },
                    )
                }
            }
            onNodeWithText("Cable cut square").performClick()
            waitForIdle()
            assertEquals(listOf("cut" to true), changes)
        }

    @Test
    fun wholeSandboxAfterUsingEveryComponent() =
        runDesktopComposeUiTest(WIDTH, TALL) {
            setContent { Sandbox(initialMuted = true) }
            dragOnto(onNodeWithText("Dull, grainy surface"), onNodeWithText("Cold joint"))
            dragOnto(onNodeWithText("Solder joins two pads"), onNodeWithText("Bridge"))
            onNodeWithTag("classify-check").performClick()
            dragOnto(onNodeWithText("Resistor"), onNodeWithText("R1"))
            dragOnto(onNodeWithText("LED"), onNodeWithText("D1"))
            onNodeWithTag("dial").performTouchInput {
                down(Offset(width * 0.1f, height * 0.5f))
                moveTo(Offset(width * 0.5f, height * 0.05f))
                moveTo(Offset(width * 0.62f, height * 0.08f))
                up()
            }
            onNodeWithTag("value-check").performClick()
            onNodeWithTag("hold").performScrollTo()
            onNodeWithTag("hold").performTouchInput {
                down(Offset(centerX, bottom - HOLD_BUTTON_CENTER_FROM_BOTTOM.dp.toPx())) // the round button
                advanceEventTime(1600)
                up()
            }
            onNodeWithText("Cable cut square").performClick()
            onNodeWithText("Connector clip facing down").performClick()
            onNodeWithTag("event-Correct").performClick()
            waitForIdle()
            onNodeWithTag("classify-status").assertTextEquals("2 / 6 sorted · 2 right")
            onNodeWithTag("place-status").assertTextEquals("2 / 3 parts placed right")
            onNodeWithTag("hold-status").assertTextContains("Good crimp at", substring = true) // ~80 %, frame timing
            onNodeWithTag("checklist-status").assertTextEquals("2 / 4 checked")
            onNodeWithTag("feedback-status").assertTextEquals("Played: Correct")
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "5-all-components-light.png"))
            onNodeWithTag("dark").performClick()
            waitForIdle()
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "6-all-components-dark.png"))
        }

    private companion object {
        const val DRAG_STEPS = 12
        const val WIDTH = 1480
        const val TALL = 2300
        const val HOLD_BUTTON_CENTER_FROM_BOTTOM = 48
    }
}
