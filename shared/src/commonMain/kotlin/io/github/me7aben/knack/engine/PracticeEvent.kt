package io.github.me7aben.knack.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What happened in a practice, in order. The engine appends one event per meaningful change, so the
 * same answers always give the same events on every platform. The live class, the attempt history
 * and the feedback layer all read from here instead of guessing from state differences.
 */
@Serializable
sealed interface PracticeEvent {
    val atMillis: Long

    @Serializable
    @SerialName("started")
    data class Started(
        val procedureId: String,
        val mode: Mode,
        override val atMillis: Long,
    ) : PracticeEvent

    @Serializable
    @SerialName("hint")
    data class HintShown(
        val stepId: String,
        override val atMillis: Long,
    ) : PracticeEvent

    @Serializable
    @SerialName("answered")
    data class Answered(
        val stepId: String,
        val verdict: Verdict,
        /** Sorted, so the trace does not depend on set iteration order. */
        val wrongIds: List<String>,
        override val atMillis: Long,
    ) : PracticeEvent

    @Serializable
    @SerialName("stepDone")
    data class StepDone(
        val stepId: String,
        val passed: Boolean,
        override val atMillis: Long,
    ) : PracticeEvent

    @Serializable
    @SerialName("finished")
    data class Finished(
        override val atMillis: Long,
    ) : PracticeEvent
}

/**
 * A practice as JSON Lines: one event per line, stable field order. Two runs with the same answers
 * give byte-identical traces, which makes "it behaves the same everywhere" a test instead of a hope.
 */
object Trace {
    private val json = Json { encodeDefaults = true }

    fun encode(events: List<PracticeEvent>): String =
        events.joinToString("\n") { json.encodeToString(PracticeEvent.serializer(), it) }

    fun decode(text: String): List<PracticeEvent> =
        text
            .lineSequence()
            .filter { it.isNotBlank() }
            .map {
                json.decodeFromString(
                    PracticeEvent.serializer(),
                    it,
                )
            }.toList()
}
