package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.interaction.OrderList
import io.github.me7aben.knack.ui.interaction.TapZone
import io.github.me7aben.knack.ui.interaction.TapZoneImage
import io.github.me7aben.knack.ui.kit.BENT_PIN_INDEX
import io.github.me7aben.knack.ui.kit.ConnectorPainter
import io.github.me7aben.knack.ui.kit.PinZones
import io.github.me7aben.knack.ui.kit.T568B
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Drives the interaction components with real pointer input. Screenshots of each state go to
 * `desktopApp/build/sandbox-captures/` (not versioned).
 */
@OptIn(ExperimentalTestApi::class)
class SandboxTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun SemanticsNodeInteraction.tapZone(zone: TapZone) =
        performTouchInput {
            click(Offset(width * (zone.left + zone.right) / 2, height * (zone.top + zone.bottom) / 2))
        }

    private fun SemanticsNodeInteraction.longPressDrag(dy: Float) =
        performTouchInput {
            down(center)
            advanceEventTime(LONG_PRESS_MILLIS)
            repeat(DRAG_STEPS) { moveBy(Offset(0f, dy / DRAG_STEPS)) }
            up()
        }

    @Test
    fun longPressAndDragMovesAnItemAndReportsTheNewOrder() =
        runComposeUiTest {
            var reported: List<String>? = null
            setContent {
                KnackTheme {
                    OrderList(T568B.items, onOrderChanged = { reported = it }, modifier = Modifier.width(420.dp))
                }
            }
            val first = onNodeWithText("White / orange")
            first.longPressDrag(dy = first.fetchSemanticsNode().size.height * 1.2f)
            waitForIdle()
            assertEquals(listOf("orange", "white-orange") + T568B.ids.drop(2), assertNotNull(reported))
        }

    @Test
    fun tapOutsideEveryZoneReportsANormalizedMiss() =
        runComposeUiTest {
            var miss: Offset? = null
            var tapped: String? = null
            setContent {
                KnackTheme {
                    TapZoneImage(
                        painter = ConnectorPainter(T568B.colors),
                        zones = PinZones,
                        onZoneTapped = { tapped = it },
                        onMiss = { miss = it },
                        modifier = Modifier.width(400.dp).testTag("image"),
                    )
                }
            }
            onNodeWithTag("image").performTouchInput { click(Offset(width * 0.02f, height * 0.95f)) }
            onNodeWithTag("image").tapZone(PinZones[2])
            waitForIdle()
            val m = assertNotNull(miss)
            assertEquals(0.02f, m.x, absoluteTolerance = 0.01f)
            assertEquals(0.95f, m.y, absoluteTolerance = 0.01f)
            assertEquals("3", tapped)
        }

    @Test
    fun sandboxOrderDemoChecksTheOrder() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { Sandbox(initialMuted = true) }
            onNodeWithTag("order-status").assertTextEquals("Not checked")
            onNodeWithTag("order-check").performClick()
            waitForIdle()
            val status = onNodeWithTag("order-status").fetchSemanticsNode().config.toString()
            assert("/ 8 in place" in status) { status }
            save("1-order-checked-light")
        }

    @Test
    fun sandboxFindTheFault() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { Sandbox(initialMuted = true) }
            val image = onNodeWithTag("fault")
            image.tapZone(PinZones[0])
            waitForIdle()
            onNodeWithTag("fault-status").assertTextEquals("Not that one (contact 1)")
            image.tapZone(PinZones[BENT_PIN_INDEX])
            waitForIdle()
            onNodeWithTag("fault-status").assertTextEquals("Found it: contact 6")
            save("2-fault-found-light")
        }

    @Test
    fun sandboxSequenceInDarkTheme() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { Sandbox(initialDark = true, initialMuted = true) }
            val image = onNodeWithTag("sequence")
            image.tapZone(PinZones[2]) // wrong first stop: ignored, flashes critical
            waitForIdle()
            onNodeWithTag("sequence-status").assertTextEquals("0 / 8")
            PinZones.take(5).forEach { image.tapZone(it) }
            waitForIdle()
            onNodeWithTag("sequence-status").assertTextEquals("5 / 8")
            save("3-sequence-5-of-8-dark")
            PinZones.drop(5).forEach { image.tapZone(it) }
            waitForIdle()
            onNodeWithTag("sequence-status").assertTextEquals("Sequence complete")
            save("4-sequence-complete-dark")
        }

    private fun androidx.compose.ui.test.ComposeUiTest.save(name: String) {
        val image = onRoot().captureToImage().toAwtImage()
        ImageIO.write(image, "png", File(captures, "$name.png"))
    }

    private companion object {
        const val WIDTH = 1480
        const val HEIGHT = 940
        const val LONG_PRESS_MILLIS = 700L
        const val DRAG_STEPS = 12
    }
}
