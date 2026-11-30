package io.github.me7aben.knack.editor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class KitDraftTest {
    @Test
    fun theTemplateIsAKitEveryPhoneCanOpen() {
        val ready = assertIs<DraftCheck.Ready>(KitDraft.check(KitDraft.template))
        assertEquals("my-new-kit", ready.procedure.id)
        assertEquals(3, ready.procedure.steps.size)
    }

    @Test
    fun brokenJsonSaysWhatIsWrong() {
        val problems = assertIs<DraftCheck.Problems>(KitDraft.check("{ \"id\": "))
        assertTrue(
            problems.errors
                .single()
                .message
                .contains("procedure.json"),
            problems.errors.toString(),
        )
    }

    @Test
    fun aStepWithoutItsAnswerIsReportedWithItsId() {
        val noAnswer =
            KitDraft.template.replace(
                "\"correctOrder\": [\"measure\", \"mark\", \"cut\"]",
                "\"correctOrder\": []",
            )
        val problems = assertIs<DraftCheck.Problems>(KitDraft.check(noAnswer))
        assertTrue(problems.errors.any { it.stepId == "sequence" }, problems.errors.toString())
    }

    @Test
    fun anImageIsAProblemBecauseSharedKitsCarryNone() {
        val withImage =
            KitDraft.template.replace(
                "\"id\": \"voltage\",",
                "\"id\": \"voltage\", \"image\": \"images/psu.jpg\",",
            )
        assertIs<DraftCheck.Problems>(KitDraft.check(withImage))
    }
}
