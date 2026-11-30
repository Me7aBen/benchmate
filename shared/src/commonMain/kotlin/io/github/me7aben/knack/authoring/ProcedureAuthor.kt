package io.github.me7aben.knack.authoring

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Writes a draft practice from the text of a manual. Platforms that have a model provide one; the
 * others leave [LocalProcedureAuthor] null and the app hides the "create from a manual" entry.
 */
fun interface ProcedureAuthor {
    /** A draft for [manual]. Throws when the model cannot answer (offline, quota, bad output). */
    suspend fun draft(manual: String): AuthoringDraft
}

/** The authoring model of the running app, or null when this platform has none. */
val LocalProcedureAuthor = staticCompositionLocalOf<ProcedureAuthor?> { null }
