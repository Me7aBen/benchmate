package io.github.me7aben.knack.live

import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeEvent
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Trace
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/** The id the teacher's desktop uses as sender and receiver; the server keeps these messages. */
const val TEACHER_ID = "teacher"

/** Message types of a live class, on top of the transport's [MessageType]. */
object ClassMessage {
    /** Teacher → room: open this procedure in this mode ([ClassStart]). Also sent to late joiners. */
    const val START = "start"

    /** Student → teacher while practicing: how far they are ([ClassProgress]). */
    const val PROGRESS = "progress"

    /** Student → teacher when the practice ends: the record and its trace ([ClassResult]). */
    const val RESULT = "result"
}

/**
 * The procedure the teacher asked the class to open. [round] grows with every start, so a phone that
 * reconnects and gets the same start again keeps its practice instead of starting over.
 */
@Serializable
data class ClassStart(
    val procedureId: String,
    val mode: Mode,
    val round: Int = 0,
) {
    fun toEnvelope(): Envelope = envelope(ClassMessage.START, serializer(), this, to = null)
}

/** How far a student is: [done] of [steps] steps, with [errors] wrong answers so far. */
@Serializable
data class ClassProgress(
    val procedureId: String,
    val mode: Mode,
    val done: Int,
    val steps: Int,
    val errors: Int,
) {
    fun toEnvelope(): Envelope = envelope(ClassMessage.PROGRESS, serializer(), this, to = TEACHER_ID)

    companion object {
        fun of(state: PracticeState): ClassProgress =
            ClassProgress(
                procedureId = state.procedure.id,
                mode = state.mode,
                done = state.results.size,
                steps = state.procedure.steps.size,
                errors = state.results.sumOf { it.errors } + state.currentErrors,
            )
    }
}

/**
 * A finished attempt sent to the teacher. [trace] is [Trace.encode] of the attempt's events, so the
 * desktop can rebuild the xAPI statements; [ResultRecord.traceHash] lets it check they belong together.
 */
@Serializable
data class ClassResult(
    val record: ResultRecord,
    val trace: String,
) {
    val events: List<PracticeEvent> get() = Trace.decode(trace)

    fun toEnvelope(): Envelope = envelope(ClassMessage.RESULT, serializer(), this, to = TEACHER_ID)

    companion object {
        fun of(
            state: PracticeState,
            record: ResultRecord,
        ): ClassResult = ClassResult(record, Trace.encode(state.events))
    }
}

/** The [ClassStart] in this envelope, or null if it is another type or malformed. */
fun Envelope.classStart(): ClassStart? = payloadAs(ClassMessage.START, ClassStart.serializer())

fun Envelope.classProgress(): ClassProgress? = payloadAs(ClassMessage.PROGRESS, ClassProgress.serializer())

fun Envelope.classResult(): ClassResult? = payloadAs(ClassMessage.RESULT, ClassResult.serializer())

private fun <T> envelope(
    type: String,
    serializer: KSerializer<T>,
    value: T,
    to: String?,
): Envelope = Envelope(type, LiveJson.encodeToJsonElement(serializer, value), to = to)

// A newer or older app may send a shape this one cannot read: ignore it, as with malformed envelopes.
private fun <T> Envelope.payloadAs(
    expected: String,
    serializer: KSerializer<T>,
): T? =
    if (type != expected) {
        null
    } else {
        try {
            LiveJson.decodeFromJsonElement(serializer, payload)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
