package io.github.me7aben.knack.authoring

import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.kit.toKitState
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthoredLibraryTest {
    private val draft =
        AuthoringDraft(
            DraftText("Change a tube", "Cambiar una cámara"),
            DraftText("Replace it."),
            listOf(DraftStep("checklist", DraftText("Gather"), items = listOf(DraftText("Pump"), DraftText("Levers")))),
        )

    @Test
    fun aPracticeFromAManualComesBackFromTheShelfTheSame() {
        val procedure = DraftMapper.map(draft, "authored-1").procedure
        val saved = SavedKit(procedure.id, AuthoredLibrary.encode(procedure))
        assertEquals(procedure, (saved.toKitState() as KitState.Ready).procedure)
    }
}
