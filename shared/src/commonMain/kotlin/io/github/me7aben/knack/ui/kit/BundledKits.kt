package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.graphics.painter.Painter
import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.PackageLoader
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.ValidationError
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.interaction.Swatch
import org.jetbrains.compose.resources.MissingResourceException

/**
 * An experience package shipped inside the app, under `composeResources/files/[folder]`.
 *
 * Until a kit has photos, it can draw its steps in code: [stepArt] gives the picture for a step
 * without an image (by step id), and [swatchFor] a color chip for items such as wires.
 */
class BundledKit(
    val folder: String,
    val art: KitArt,
    val stepArt: (Step) -> Painter? = { null },
    val swatchFor: (String) -> Swatch? = { null },
) {
    /** The kit's id: the name of its folder, e.g. `rj45-t568b`. */
    val id: String get() = folder.substringAfterLast('/')
}

/** A bundled kit after loading: ready to practice, or broken with every problem listed. */
sealed interface KitState {
    val kit: BundledKit

    data class Ready(
        override val kit: BundledKit,
        val procedure: Procedure,
    ) : KitState

    data class Broken(
        override val kit: BundledKit,
        val errors: List<ValidationError>,
    ) : KitState
}

/** The kits that come with the app. */
object BundledKits {
    /** Crimping a T568B patch cable. The plug drawing stands in for photos on the inspection step. */
    val rj45: BundledKit =
        BundledKit(
            folder = "files/kits/rj45-t568b",
            art = KitArt.Connector,
            stepArt = { step ->
                if (step.id == "inspect-plug") ConnectorPainter(T568B.colors, bentPin = BENT_PIN_INDEX) else null
            },
            swatchFor = T568B::swatchFor,
        )

    val all: List<BundledKit> = listOf(rj45)

    /**
     * Reads and validates the package of [kit] through [PackageLoader]. Bundled kits have no image
     * files yet, so any image a step names is reported as missing. [read] gets a path under
     * `composeResources` (tests that run without the Compose resource reader pass their own).
     */
    suspend fun load(
        kit: BundledKit,
        read: suspend (String) -> ByteArray = { Res.readBytes(it) },
    ): KitState {
        val path = "${kit.folder}/${PackageLoader.PROCEDURE_FILE}"
        val json =
            try {
                read(path).decodeToString()
            } catch (e: MissingResourceException) {
                return KitState.Broken(kit, listOf(ValidationError(null, "$path is missing: ${e.message}")))
            }
        return when (val result = PackageLoader.load(json, files = emptySet())) {
            is LoadResult.Loaded -> KitState.Ready(kit, result.procedure)
            is LoadResult.Invalid -> KitState.Broken(kit, result.errors)
        }
    }
}
