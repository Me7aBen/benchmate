package io.github.me7aben.knack.desktop.live

import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.live.ClassMessage
import io.github.me7aben.knack.live.ClassProgress
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.live.ClassStart
import io.github.me7aben.knack.live.Envelope
import io.github.me7aben.knack.live.TEACHER_ID
import io.github.me7aben.knack.live.classProgress
import io.github.me7aben.knack.live.classResult
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.ui.live.RoomNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

private const val MAX_RESULTS = 1_000

/**
 * The class running in a [LiveServer] room: the procedure the teacher started, how far each bench is
 * and every finished attempt. Results stay after a student leaves; [newClass] forgets them. The server
 * hands it the messages sent to the teacher and gives it a way to [broadcast], to tell it the benches
 * [changed] and to [note] a line in the log.
 */
class LiveClass internal constructor(
    private val broadcast: (Envelope) -> Unit,
    private val changed: () -> Unit,
    private val note: (RoomNote) -> Unit,
) {
    private val rounds = AtomicInteger()
    private val progress = ConcurrentHashMap<String, ClassProgress>()
    private val lastResults = ConcurrentHashMap<String, ResultRecord>()
    private val mutableResults = MutableStateFlow<List<ClassResult>>(emptyList())
    private val mutableCurrent = MutableStateFlow<ClassStart?>(null)

    /** Every attempt finished in this class, oldest first; one per learner and trace. */
    val results: StateFlow<List<ClassResult>> = mutableResults.asStateFlow()

    /** The procedure the teacher started last, or null before the first one. */
    val current: StateFlow<ClassStart?> = mutableCurrent.asStateFlow()

    /**
     * Asks every phone (and the ones that join later) to open [procedureId] in [mode]; [title] is for
     * the log. Returns what was sent.
     */
    fun start(
        procedureId: String,
        mode: Mode,
        title: String,
    ): ClassStart {
        val start = ClassStart(procedureId, mode, round = rounds.incrementAndGet())
        mutableCurrent.value = start
        progress.clear()
        changed()
        note(RoomNote.Started(title, mode))
        broadcast(startEnvelope(start))
        return start
    }

    /** Forgets the results, the progress and the current procedure; the students stay in the room. */
    fun newClass() {
        mutableCurrent.value = null
        mutableResults.value = emptyList()
        progress.clear()
        lastResults.clear()
        changed()
    }

    /** What a student joining now must get: the current start, if any. */
    internal fun welcome(): Envelope? = mutableCurrent.value?.let(::startEnvelope)

    /** How far bench [id] is in the current practice, and its last finished attempt. */
    internal fun bench(id: String): Pair<ClassProgress?, ResultRecord?> = progress[id] to lastResults[id]

    internal fun forget(id: String) {
        progress.remove(id)
        lastResults.remove(id)
    }

    /** Keeps a progress or result message that [name] (bench [id]) sent to the teacher. */
    internal fun keep(
        id: String,
        name: String,
        envelope: Envelope,
    ) {
        when (envelope.type) {
            ClassMessage.PROGRESS -> envelope.classProgress()?.let { progress[id] = it }
            ClassMessage.RESULT -> envelope.classResult()?.let { record(id, name, it) }
            else -> return
        }
        changed()
    }

    // The learner is the name they joined with, whatever the phone wrote in the record.
    private fun record(
        id: String,
        name: String,
        result: ClassResult,
    ) {
        val kept = result.copy(record = result.record.copy(learner = name))
        progress.remove(id)
        lastResults[id] = kept.record
        mutableResults.update { all ->
            val others = all.filterNot { it.record.traceHash == kept.record.traceHash && it.record.learner == name }
            (others + kept).takeLast(MAX_RESULTS)
        }
        note(RoomNote.Finished(name, kept.record.percent, kept.record.criticalErrors > 0))
    }

    private fun startEnvelope(start: ClassStart) = start.toEnvelope().copy(from = TEACHER_ID)
}
