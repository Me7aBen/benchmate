package io.github.me7aben.knack.authoring

import io.github.me7aben.knack.coach.CoachHint
import io.github.me7aben.knack.coach.HintSource
import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PolisherTest {
    private val manual =
        "Remove the red probe first, so the circuit is open. Then remove the black probe. Turn the dial to OFF."

    private val procedure =
        DraftMapper
            .map(
                AuthoringDraft(
                    DraftText("Disconnect"),
                    DraftText("Finish the measurement."),
                    listOf(
                        DraftStep(
                            "order",
                            DraftText("Disconnect the probes"),
                            items =
                                listOf(
                                    DraftText("Red probe", "Punta roja"),
                                    DraftText("Black probe", "Punta negra"),
                                ),
                        ),
                    ),
                ),
                "x",
            ).procedure

    private fun red(polished: Polished) =
        (polished.procedure.steps.single() as Step.Order).items.first { it.label.en == "Red probe" }

    @Test
    fun completesSentencesThatNameTheItemAndComeFromTheManual() =
        runTest {
            val prompts = mutableListOf<String>()
            val writer =
                ShortWriter { prompt ->
                    prompts += prompt
                    val ending = if ("Spanish" in prompt) "Para abrir el circuito." else "to open the circuit first."
                    CoachHint(ending, HintSource.OnDevice)
                }
            val polished = Polisher(writer, manual).polish(procedure)
            assertEquals("\"Red probe\" comes at number 1 to open the circuit first.", red(polished).explain?.en)
            assertEquals("«Punta roja» va en el lugar 1 para abrir el circuito.", red(polished).explain?.es)
            assertNotNull(
                polished.procedure.steps
                    .single()
                    .hint,
            )
            assertEquals(6, polished.onDevice)
            assertTrue(prompts.first().contains("Remove the red probe first"))
        }

    @Test
    fun emptyOrUngroundedEndingsAreLeftOut() =
        runTest {
            val writer = ShortWriter { CoachHint("It is the first step in the sequence.", HintSource.OnDevice) }
            val polished = Polisher(writer, manual).polish(procedure)
            assertNull(red(polished).explain)
            assertNull(
                polished.procedure.steps
                    .single()
                    .hint,
            )
            assertEquals(0, polished.onDevice)
        }

    @Test
    fun anEchoedStartIsNotRepeated() =
        runTest {
            val writer =
                ShortWriter { prompt ->
                    CoachHint(prompt.substringAfter("Sentence: ") + " so the circuit opens first", HintSource.Cloud)
                }
            val polished = Polisher(writer, manual).polish(procedure)
            assertEquals("\"Red probe\" comes at number 1 so the circuit opens first.", red(polished).explain?.en)
            assertEquals(6, polished.inCloud)
        }
}
