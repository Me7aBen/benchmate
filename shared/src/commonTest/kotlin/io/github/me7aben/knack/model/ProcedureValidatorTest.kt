package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProcedureValidatorTest {
    private fun errorsFor(vararg steps: Step) = ProcedureValidator.validate(Fixtures.procedure(steps.toList()))

    private fun assertOneErrorOn(
        stepId: String,
        errors: List<ValidationError>,
    ) {
        assertEquals(1, errors.size, "errors: $errors")
        assertEquals(stepId, errors.single().stepId)
    }

    @Test
    fun sampleProcedureIsValid() {
        assertEquals(emptyList(), ProcedureValidator.validate(Fixtures.procedure()))
    }

    @Test
    fun rejectsOtherSchemaVersions() {
        val errors = ProcedureValidator.validate(Fixtures.procedure().copy(schemaVersion = 2))
        assertEquals(listOf(null), errors.map { it.stepId })
    }

    @Test
    fun rejectsEmptyProcedures() {
        assertEquals(1, errorsFor().size)
    }

    @Test
    fun rejectsDuplicateStepIds() {
        assertTrue(errorsFor(Fixtures.order, Fixtures.order).isNotEmpty())
    }

    @Test
    fun orderMustBeAPermutationOfTheItems() {
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(correctOrder = listOf("a", "b"))))
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(correctOrder = listOf("a", "b", "z"))))
    }

    @Test
    fun tapZoneAnswersMustExist() {
        assertOneErrorOn("tap", errorsFor(Fixtures.tapZone.copy(correctZoneIds = setOf("missing"))))
        assertOneErrorOn("tap", errorsFor(Fixtures.tapZone.copy(correctZoneIds = emptySet())))
    }

    @Test
    fun tapSequenceAnswersMustExist() {
        assertOneErrorOn("sequence", errorsFor(Fixtures.tapSequence.copy(correctSequence = listOf("n1", "nx"))))
        assertOneErrorOn("sequence", errorsFor(Fixtures.tapSequence.copy(correctSequence = emptyList())))
    }

    @Test
    fun everyPieceMustBePlacedOnAnExistingTarget() {
        assertOneErrorOn("drag", errorsFor(Fixtures.dragToTarget.copy(placement = mapOf("joint1" to "good"))))
        assertOneErrorOn(
            "drag",
            errorsFor(Fixtures.dragToTarget.copy(placement = mapOf("joint1" to "good", "joint2" to "bin"))),
        )
    }

    @Test
    fun setValueTargetMustBeInRange() {
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(target = 2000.0)))
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(min = 1000.0, max = 0.0, target = 500.0)))
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(tolerance = -1.0)))
    }

    @Test
    fun holdWindowMustBeInsideTheGauge() {
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(windowStart = 0.9f, windowEnd = 0.7f)))
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(windowEnd = 1.2f)))
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(fillMillis = 0)))
    }

    @Test
    fun checklistNeedsItems() {
        assertOneErrorOn("check", errorsFor(Fixtures.checklist.copy(items = emptyList())))
    }
}
