package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.StepScore
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.catalog.KitCard
import io.github.me7aben.knack.ui.live.LiveRoomPanel
import io.github.me7aben.knack.ui.live.RoomNote
import io.github.me7aben.knack.ui.live.RoomParticipant
import io.github.me7aben.knack.ui.result.ResultScreen
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** The bench screens drawn with sample data, saved as images to compare with the design. */
@OptIn(ExperimentalTestApi::class)
class ScreensTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private val steps = listOf("Strip", "Untwist", "Flatten", "Order", "Trim", "Insert", "Crimp", "Test")

    private fun score(vararg deductions: List<Deduction>) =
        steps.indices.map { StepScore(steps[it], 100, deductions.getOrElse(it) { emptyList() }) }

    @Test
    fun catalogWithKits() =
        runDesktopComposeUiTest(width = 420, height = 900) {
            setContent {
                KnackTheme {
                    CatalogScreen(
                        kits =
                            listOf(
                                KitCard(
                                    "rj45",
                                    "Crimp an RJ45 cable",
                                    steps = 8,
                                    criticalSteps = 1,
                                    art = KitArt.Connector,
                                ),
                                KitCard("kit", "Change a wheel", steps = 5),
                                KitCard("led", "LED on a breadboard", steps = 5),
                            ),
                        onPractice = {},
                        onExam = {},
                        onJoinLive = {},
                        streakDays = 5,
                    )
                }
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("kit-rj45").assertIsDisplayed()
            save("9-catalog.png")
        }

    @Test
    fun appOpensTheJoinCardFromTheCatalog() =
        runDesktopComposeUiTest(width = 420, height = 900) {
            setContent { App() }
            // One tap: the catalog's join button opens the form ready to fill in.
            onNodeWithTag("catalog-join").performClick()
            onNodeWithTag("live-status").assertIsDisplayed()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("10-join-live.png")
        }

    @Test
    fun teacherKitsInSettingsOpenTheLiveClass() =
        runDesktopComposeUiTest(width = 420, height = 900) {
            setContent { App() }
            onNodeWithTag("nav-Settings").performClick()
            onNodeWithTag("settings-teacher-kits").performClick()
            // The teacher's kits arrive with the live class, so the button opens its card on the catalog.
            onNodeWithTag("live-status").assertIsDisplayed()
        }

    @Test
    fun resultPassedAndCritical() {
        runDesktopComposeUiTest(width = 420, height = 1100) {
            val passed =
                Score(
                    points = 655,
                    maxPoints = 800,
                    passed = true,
                    criticalErrors = 0,
                    overTime = false,
                    percent = 85,
                    steps =
                        score(
                            emptyList(),
                            emptyList(),
                            emptyList(),
                            listOf(Deduction.WrongAnswer),
                            emptyList(),
                            listOf(Deduction.HintUsed),
                        ),
                )
            setContent { KnackTheme { ResultScreen("Crimp an RJ45 cable (T568B)", passed, steps, {}, {}) } }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("result-grade").assertTextEquals("17/20")
            save("11-result-passed.png")
        }
        runDesktopComposeUiTest(width = 420, height = 1100) {
            val critical =
                Score(
                    points = 600,
                    maxPoints = 800,
                    passed = false,
                    criticalErrors = 1,
                    overTime = false,
                    percent = 75,
                    steps = score(*Array(6) { emptyList() }, listOf(Deduction.CriticalError)),
                )
            setContent { KnackTheme { ResultScreen("Exam · Crimp an RJ45 cable", critical, steps, {}, {}) } }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("12-result-critical.png")
        }
    }

    @Test
    fun teacherRoom() =
        runDesktopComposeUiTest(width = 1440, height = 900) {
            setContent {
                KnackTheme {
                    LiveRoomPanel(
                        room = "0427",
                        joinUri = "knack://join?host=192.168.1.20&port=8765&room=0427",
                        address = "192.168.1.20:8765",
                        participants =
                            listOf("Lucía", "Mateo", "Diego", "Camila", "Joaquín", "Valeria", "Thiago").mapIndexed {
                                i,
                                name,
                                ->
                                RoomParticipant("c$i", name, roundTripMillis = if (i % 3 == 0) null else 20L + i * 7)
                            },
                        log =
                            listOf(
                                RoomNote.Joined("Lucía"),
                                RoomNote.Joined("Mateo"),
                                RoomNote.Answered("Diego", 34),
                            ),
                        onPingAll = {},
                    )
                }
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("live-count").assertTextEquals("7")
            save("13-teacher-room.png")
        }

    private fun androidx.compose.ui.test.ComposeUiTest.save(name: String) =
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))

    private companion object {
        const val SETTLE_MILLIS = 1_500L
    }
}
