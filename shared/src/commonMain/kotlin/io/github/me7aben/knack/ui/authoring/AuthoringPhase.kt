package io.github.me7aben.knack.ui.authoring

import io.github.me7aben.knack.authoring.AuthoredProcedure

/** Where the teacher is in turning a manual into a practice. */
sealed interface AuthoringPhase {
    data object Editing : AuthoringPhase

    data object Generating : AuthoringPhase

    data class Done(
        val result: AuthoredProcedure,
    ) : AuthoringPhase

    data object Failed : AuthoringPhase
}
