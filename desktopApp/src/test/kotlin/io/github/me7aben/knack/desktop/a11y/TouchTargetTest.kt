package io.github.me7aben.knack.desktop.a11y

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every clickable on the main phone screens is at least 48 × 48 dp (Material and WCAG 2.5.5). */
@OptIn(ExperimentalTestApi::class)
class TouchTargetTest {
    private fun ComposeUiTest.assertTargets(screen: String) {
        mainClock.advanceTimeBy(1_500)
        val density = density.density
        val small =
            onAllNodes(isRoot())
                .fetchSemanticsNodes()
                .flatMap { it.all() }
                .filter { SemanticsActions.OnClick in it.config }
                .map { node ->
                    val w = node.touchBoundsInRoot.width / density
                    val h = node.touchBoundsInRoot.height / density
                    Triple(node, w, h)
                }.filter { (_, w, h) -> w < 47.5f || h < 47.5f }
        val lines =
            small.map { (node, w, h) ->
                val label =
                    node.config.getOrNull(SemanticsProperties.TestTag)
                        ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
                        ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                "${"%.0f".format(w)}×${"%.0f".format(h)} dp · $label"
            }
        assertEquals(emptyList(), lines, "touch targets under 48 dp on $screen")
    }

    private fun SemanticsNode.all(): List<SemanticsNode> = listOf(this) + children.flatMap { it.all() }

    @Test
    fun mainScreens() =
        runDesktopComposeUiTest(width = 420, height = 900) {
            setContent { App() }
            waitUntil(
                timeoutMillis = 10_000,
            ) { onAllNodes(hasTestTag("kit-solar-battery-check")).fetchSemanticsNodes().isNotEmpty() }
            assertTargets("catalog")
            onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("kit-solar-battery-check")))[0].performClick()
            waitUntil(
                timeoutMillis = 10_000,
            ) { onAllNodes(hasTestTag("step-close")).fetchSemanticsNodes().isNotEmpty() }
            assertTargets("practice")
            onNodeWithTag("step-close").performClick()
            waitUntil(
                timeoutMillis = 10_000,
            ) { onAllNodes(hasTestTag("nav-Progress")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag("nav-Progress").performClick()
            assertTargets("progress")
            onNodeWithTag("nav-Settings").performClick()
            assertTargets("settings")
        }
}
