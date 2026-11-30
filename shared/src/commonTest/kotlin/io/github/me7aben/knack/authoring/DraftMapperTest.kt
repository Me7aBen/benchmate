package io.github.me7aben.knack.authoring

import io.github.me7aben.knack.model.Step
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DraftMapperTest {
    private fun t(en: String) = DraftText(en, "$en (es)")

    private val draft =
        AuthoringDraft(
            title = t("Change a bike tube"),
            summary = t("Replace a flat inner tube."),
            steps =
                listOf(
                    DraftStep("checklist", t("Gather tools"), items = listOf(t("Tire levers"), t("Pump"))),
                    DraftStep(
                        "order",
                        t("Remove the wheel"),
                        items = listOf(t("Open brake"), t("Open lever"), t("Pull wheel")),
                    ),
                    DraftStep(
                        "setValue",
                        t("Inflate"),
                        critical = true,
                        min = 0.0,
                        max = 100.0,
                        target = 60.0,
                        tolerance = 5.0,
                        unit = "psi",
                    ),
                    DraftStep("hold", t("Press the valve"), holdSeconds = 2.0),
                ),
        )

    @Test
    fun aGoodDraftBecomesAValidProcedure() {
        val result = DraftMapper.map(draft, "bike-tube")
        assertTrue(result.valid, result.errors.toString())
        assertEquals(4, result.procedure.steps.size)
        assertEquals(listOf("step-1", "step-2", "step-3", "step-4"), result.procedure.steps.map { it.id })
        assertTrue(result.procedure.steps[2].critical)
        assertEquals(
            "Inflate (es)",
            result.procedure.steps[2]
                .instruction
                .forLanguage("es"),
        )
    }

    @Test
    fun orderItemsAreShuffledButTheAnswerKeepsTheDraftOrder() {
        val order = DraftMapper.map(draft, "bike-tube").procedure.steps[1] as Step.Order
        assertEquals(listOf("step-2-item-1", "step-2-item-2", "step-2-item-3"), order.correctOrder)
        assertNotEquals(order.correctOrder, order.items.map { it.id })
    }

    @Test
    fun aHoldGetsAWindowAroundTheAskedTime() {
        val hold = DraftMapper.map(draft, "bike-tube").procedure.steps[3] as Step.Hold
        assertEquals(3000, hold.fillMillis)
        assertTrue(hold.windowStart < 2f / 3 && 2f / 3 < hold.windowEnd)
    }

    @Test
    fun brokenStepsAreDroppedAndReported() {
        val bad =
            draft.copy(
                steps =
                    draft.steps +
                        listOf(
                            DraftStep("tapZone", t("Tap the valve")),
                            DraftStep("setValue", t("Set torque"), min = 0.0),
                            DraftStep("setValue", t("No numbers")),
                            DraftStep("order", t("One item"), items = listOf(t("Only"))),
                        ),
            )
        val result = DraftMapper.map(bad, "bike-tube")
        assertEquals(listOf("Tap the valve", "Set torque", "No numbers", "One item"), result.dropped)
        assertTrue(result.valid)
    }

    @Test
    fun theValidatorHasTheLastWord() {
        val result = DraftMapper.map(draft.copy(steps = emptyList()), "x")
        assertTrue(!result.valid)
        assertEquals(null, result.errors.single().stepId)
    }

    @Test
    fun aDialTooNarrowForItsTargetIsWidened() {
        val narrow = DraftStep("setValue", t("Inflate"), min = 0.0, max = 10.0, target = 60.0)
        val step =
            DraftMapper
                .map(draft.copy(steps = listOf(narrow)), "x")
                .procedure.steps
                .single() as Step.SetValue
        assertEquals(120.0, step.max)
    }

    @Test
    fun readsTheJsonAModelWrites() {
        val json =
            """{"title":{"en":"T","es":"T"},"summary":{"en":"S"},"steps":[
              {"type":"checklist","instruction":{"en":"Check"},"items":[{"en":"A"},{"en":"B"}],"extra":1}]}"""
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString(AuthoringDraft.serializer(), json)
        assertTrue(DraftMapper.map(parsed, "x").valid)
    }

    @Test
    fun theShuffleNeverReturnsTheSameOrder() {
        repeat(50) { seed -> assertNotEquals(listOf(1, 2), DraftMapper.shuffled(listOf(1, 2), seed)) }
    }

    @Test
    fun aRangeWithoutTargetBecomesTheAcceptedValues() {
        val reading = DraftStep("setValue", t("Read the supply"), min = 11.5, max = 12.5, unit = "V")
        val step =
            DraftMapper
                .map(draft.copy(steps = listOf(reading)), "x")
                .procedure.steps
                .single() as Step.SetValue
        assertEquals(12.0, step.target)
        assertEquals(0.5, step.tolerance)
        assertTrue(step.min == 0.0 && step.max >= 24.0)
    }

    @Test
    fun aTargetWithoutDialLimitsGetsAWiderDial() {
        val torque = DraftStep("setValue", t("Torque"), target = 40.0, tolerance = 2.0, unit = "Nm")
        val step =
            DraftMapper
                .map(draft.copy(steps = listOf(torque)), "x")
                .procedure.steps
                .single() as Step.SetValue
        assertEquals(0.0, step.min)
        assertEquals(80.0, step.max)
    }

    @Test
    fun repeatedStepsAndNoisyUnitsAreCleanedUp() {
        val dial = DraftStep("setValue", t("Set the dial"), target = 20.0, unit = "V ভূম/V/V? no, unit")
        val result = DraftMapper.map(draft.copy(steps = listOf(dial, dial, dial)), "x")
        val step = result.procedure.steps.single() as Step.SetValue
        assertEquals(null, step.unit)
        assertEquals(listOf("Set the dial", "Set the dial"), result.dropped)
        assertTrue(DraftMapper.looksLikeUnit("N·m") && DraftMapper.looksLikeUnit("psi"))
    }

    @Test
    fun stepsAboutAnotherTopicAreDroppedAsInvented() {
        val manual = "Measuring DC voltage. Plug the black probe into the COM jack and the red probe into the V jack."
        val steps =
            listOf(
                DraftStep(
                    "checklist",
                    t("Plug the probes"),
                    items = listOf(t("Black probe in COM jack"), t("Red probe in V jack")),
                ),
                DraftStep("setValue", DraftText("Select [General].", "Selecciona [General]."), target = 0.0),
                DraftStep(
                    "order",
                    DraftText("Open Date and time settings", "Abre Fecha y hora"),
                    items = listOf(t("Time zone"), t("Auto")),
                ),
            )
        val result = DraftMapper.map(draft.copy(steps = steps), "x", source = manual)
        assertEquals(1, result.procedure.steps.size)
        assertEquals(listOf("Select [General].", "Open Date and time settings"), result.dropped)
    }

    @Test
    fun aSpanishManualGroundsTheSpanishText() {
        val manual = "Conecta la sonda negra en el conector COM y la sonda roja en el conector V."
        val step =
            DraftStep(
                "checklist",
                DraftText("Plug the probes", "Conecta las sondas"),
                items =
                    listOf(
                        DraftText("Black probe in COM", "Sonda negra en COM"),
                        DraftText("Red probe in V", "Sonda roja en V"),
                    ),
            )
        assertEquals(
            1,
            DraftMapper
                .map(draft.copy(steps = listOf(step)), "x", source = manual)
                .procedure.steps.size,
        )
    }

    @Test
    fun anExactValueGetsADialThatClicks() {
        val range = DraftStep("setValue", t("Set the 20 V range"), target = 20.0, unit = "V")
        val step =
            DraftMapper
                .map(draft.copy(steps = listOf(range)), "x")
                .procedure.steps
                .single() as Step.SetValue
        assertEquals(1.0, step.step)
        val fine = DraftStep("setValue", t("Inflate"), target = 2.5, tolerance = 0.0)
        assertEquals(
            0.1,
            (
                DraftMapper
                    .map(draft.copy(steps = listOf(fine)), "x")
                    .procedure.steps
                    .single() as Step.SetValue
            ).step,
        )
    }
}
