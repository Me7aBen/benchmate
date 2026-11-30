package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.graphics.painter.Painter
import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.PackageLoader
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.ValidationError
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.trace_stop_led
import io.github.me7aben.knack.resources.trace_stop_minus
import io.github.me7aben.knack.resources.trace_stop_plus
import io.github.me7aben.knack.resources.trace_stop_resistor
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
    /** For a tap-sequence step that follows the current: its stops, in order, for the legend. */
    val traceStops: (Step) -> List<TraceStop>? = { null },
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
    /** Crimping a T568B patch cable. The drawing of the plug from above stands in for photos on the inspection step. */
    val rj45: BundledKit =
        BundledKit(
            folder = "files/kits/rj45-t568b",
            art = KitArt.Connector,
            stepArt = { step ->
                if (step.id == "inspect-plug") PlugTopPainter(T568B.colors, shortWire = SHORT_WIRE_INDEX) else null
            },
            swatchFor = T568B::swatchFor,
        )

    /** Lighting an LED on a breadboard. The LED close-up and the finished board stand in for photos. */
    val breadboard: BundledKit =
        BundledKit(
            folder = "files/kits/breadboard-led",
            art = KitArt.Breadboard,
            stepArt = { step ->
                when (step.id) {
                    "find-anode" -> LedPainter()
                    "trace-current" -> BreadboardPainter()
                    else -> null
                }
            },
            traceStops = { step -> if (step.id == "trace-current") BreadboardTrace.Stops else null },
        )

    /** Checking a 12 V solar battery: plain steps, the kind the authoring tool writes from a manual. */
    val solarBattery: BundledKit = BundledKit(folder = "files/kits/solar-battery-check", art = KitArt.Multimeter)

    /** Wiring a small off-grid solar home system in the safe order. */
    val solarHome: BundledKit = BundledKit(folder = "files/kits/solar-home-system", art = KitArt.Solar)

    /** Changing a bicycle inner tube. */
    val bikeTube: BundledKit = BundledKit(folder = "files/kits/bike-tube-change", art = KitArt.Wheel)

    /** The kits Benchmate ships: workshop skills for places with little or no connection. */
    val all: List<BundledKit> = listOf(solarBattery, solarHome, bikeTube)

    /** Kits with hand-drawn scenes, kept to exercise the scene code; the app does not ship them. */
    val sceneKits: List<BundledKit> = listOf(rj45, breadboard)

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

/** The four stops of the current on the breadboard kit, with their legend colors and badge places. */
object BreadboardTrace {
    val Stops: List<TraceStop> =
        listOf(
            TraceStop(
                "plus-rail",
                Res.string.trace_stop_plus,
                androidx.compose.ui.graphics
                    .Color(0xFFD32F2F),
                androidx.compose.ui.geometry
                    .Offset(-34f, -18f),
            ),
            TraceStop(
                "resistor",
                Res.string.trace_stop_resistor,
                androidx.compose.ui.graphics
                    .Color(0xFFC9A227),
                androidx.compose.ui.geometry
                    .Offset(-38f, 0f),
            ),
            TraceStop(
                "led",
                Res.string.trace_stop_led,
                androidx.compose.ui.graphics
                    .Color(0xFFD7262E),
                androidx.compose.ui.geometry
                    .Offset(38f, 0f),
            ),
            TraceStop(
                "minus-rail",
                Res.string.trace_stop_minus,
                androidx.compose.ui.graphics
                    .Color(0xFF3B6FD9),
                androidx.compose.ui.geometry
                    .Offset(36f, -14f),
            ),
        )
}
