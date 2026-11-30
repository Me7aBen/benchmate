package io.github.me7aben.knack.authoring

import io.github.me7aben.knack.model.Procedure
import kotlinx.serialization.json.Json

/**
 * Writes a practice made from a manual as the same `procedure.json` the bundled kits use, so it goes
 * on the device's kit shelf next to the teacher's kits and loads through the same package checks.
 */
object AuthoredLibrary {
    private val json = Json { prettyPrint = true }

    fun encode(procedure: Procedure): String = json.encodeToString(Procedure.serializer(), procedure)
}
