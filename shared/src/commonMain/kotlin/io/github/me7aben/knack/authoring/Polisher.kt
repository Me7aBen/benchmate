package io.github.me7aben.knack.authoring

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.me7aben.knack.coach.CoachGuard
import io.github.me7aben.knack.coach.CoachHint
import io.github.me7aben.knack.coach.HintSource
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.CancellationException

/** Writes one short text for a prompt, on the device when it can; null when it cannot. */
fun interface ShortWriter {
    suspend fun write(prompt: String): CoachHint?
}

/** The short-text model of the running app (Gemini Nano first), or null when there is none. */
val LocalShortWriter = staticCompositionLocalOf<ShortWriter?> { null }

/** What a polish pass did: the new procedure and where each text was written. */
data class Polished(
    val procedure: Procedure,
    val onDevice: Int,
    val inCloud: Int,
)

/**
 * Fills what a draft lacks, one small task at a time so it fits an on-device model: why each item of
 * an order step goes where it goes (shown when a trainee misplaces it) and a tip for steps without
 * one. Small models answer open questions with empty phrases ("It is the first step"), so each task
 * is a sentence to complete, one language per call, with the item already named by the app and the
 * manual sentences about it next to it. An ending is kept only if it is short, praises nothing and
 * reuses words of those manual sentences.
 */
class Polisher(
    private val writer: ShortWriter,
    manual: String,
) {
    private val sentences = manual.split(Regex("(?<=[.!?])\\s+|\\n+")).map(String::trim).filter(String::isNotEmpty)
    private var onDevice = 0
    private var inCloud = 0

    /** Polishes [procedure]; [progress] gets (done, total) after each task. */
    suspend fun polish(
        procedure: Procedure,
        progress: (Int, Int) -> Unit = { _, _ -> },
    ): Polished {
        val total = procedure.steps.sumOf { tasks(it) }
        var done = 0
        val tick = { progress(++done, total) }
        val steps = procedure.steps.map { step -> polishStep(step, tick) }
        return Polished(procedure.copy(steps = steps), onDevice, inCloud)
    }

    private fun tasks(step: Step): Int =
        (if (step.hint == null) 1 else 0) + ((step as? Step.Order)?.items?.count { it.explain == null } ?: 0)

    private suspend fun polishStep(
        step: Step,
        tick: () -> Unit,
    ): Step {
        val withExplains =
            if (step is Step.Order) {
                step.copy(
                    items =
                        step.items.map { item ->
                            explain(item, step).also {
                                if (item.explain ==
                                    null
                                ) {
                                    tick()
                                }
                            }
                        },
                )
            } else {
                step
            }
        if (withExplains.hint != null) return withExplains
        val tip = complete(step.instruction, ::tipStart)
        tick()
        return if (tip == null) withExplains else withHint(withExplains, tip)
    }

    private suspend fun explain(
        item: Choice,
        step: Step.Order,
    ): Choice {
        if (item.explain != null) return item
        val position = step.correctOrder.indexOf(item.id) + 1
        val text = complete(item.label, { language, name -> explainStart(language, name, position) }, step.instruction)
        return text?.let { item.copy(explain = it) } ?: item
    }

    /**
     * Asks for the ending of a sentence that starts with [start] in English and in Spanish, about
     * [subject] (and [context]). English is required; Spanish is kept when it passes too.
     */
    private suspend fun complete(
        subject: LocalizedText,
        start: (String, String) -> String,
        context: LocalizedText? = null,
    ): LocalizedText? {
        val manual = PolishText.about(sentences, "${subject.en} ${context?.en.orEmpty()}")
        val en = sentence("en", start("en", subject.en), manual) ?: return null
        val es = sentence("es", start("es", subject.es ?: subject.en), manual)
        return LocalizedText(en, es)
    }

    private suspend fun sentence(
        language: String,
        start: String,
        manual: String,
    ): String? {
        val prompt =
            buildString {
                appendLine("Manual: $manual")
                appendLine(
                    "Finish this sentence with a short purpose or reason taken from the manual (at most 12 words).",
                )
                if (language == "es") appendLine("Write the ending in Spanish.")
                appendLine("Answer with the ending only, no quotes.")
                append("Sentence: $start")
            }
        val answer = ask(prompt)
        val text =
            answer
                ?.let {
                    PolishText.join(start, it.text)
                }?.takeIf { PolishText.fits(it.second, it.first, manual) }
                ?.first
        if (text != null && answer != null) {
            if (answer.source == HintSource.OnDevice) onDevice++ else inCloud++
        }
        return text
    }

    /** A failed call is just a text left unwritten, so the error is not kept. */
    private suspend fun ask(prompt: String): CoachHint? =
        runCatching { writer.write(prompt) }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull()

    private fun withHint(
        step: Step,
        hint: LocalizedText,
    ): Step =
        when (step) {
            is Step.Order -> step.copy(hint = hint)
            is Step.Checklist -> step.copy(hint = hint)
            is Step.SetValue -> step.copy(hint = hint)
            is Step.Hold -> step.copy(hint = hint)
            is Step.TapZone -> step.copy(hint = hint)
            is Step.TapSequence -> step.copy(hint = hint)
            is Step.DragToTarget -> step.copy(hint = hint)
        }

    private companion object {
        fun explainStart(
            language: String,
            item: String,
            position: Int,
        ): String = if (language == "es") "«$item» va en el lugar $position" else "\"$item\" comes at number $position"

        fun tipStart(
            language: String,
            instruction: String,
        ): String {
            val step = instruction.trimEnd('.')
            return if (language == "es") "Consejo para «$step»:" else "Tip for \"$step\":"
        }
    }
}

/** Text checks for [Polisher]: joining a model's ending to its sentence, and whether it is worth keeping. */
internal object PolishText {
    private const val MIN_WORD = 4
    private const val STEM = 5
    private const val SENTENCES = 2
    private const val MAX_WORDS = 25
    private const val QUOTES = "\"«»“”"

    /** Stems of words about order in general, in English and Spanish; they say nothing about the topic. */
    private val GENERIC =
        listOf(
            "first",
            "second",
            "third",
            "last",
            "final",
            "next",
            "then",
            "step",
            "steps",
            "sequence",
            "order",
            "before",
            "after",
            "start",
            "begin",
            "process",
            "procedure",
            "manual",
            "because",
            "follows",
            "primero",
            "primera",
            "segundo",
            "tercero",
            "ultimo",
            "último",
            "paso",
            "pasos",
            "secuencia",
            "orden",
            "antes",
            "después",
            "despues",
            "luego",
            "proceso",
            "procedimiento",
            "porque",
            "sigue",
        ).map { it.take(STEM) }.toSet()

    /**
     * The sentence [start] + the model's ending, and the ending alone; null when there is no ending.
     * An echoed start is dropped, and after a start without a colon the ending goes in lowercase.
     */
    fun join(
        start: String,
        raw: String,
    ): Pair<String, String>? {
        val line = unquoted(CoachGuard.clean(raw.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()))
        val bare = unquoted(start)
        val rest =
            (
                if (line.startsWith(
                        bare,
                        ignoreCase = true,
                    )
                ) {
                    line.drop(bare.length)
                } else {
                    line
                }
            ).trim().trimStart(',', ':').trim()
        if (rest.isEmpty()) return null
        val ending =
            if (start.endsWith(':')) {
                rest.replaceFirstChar {
                    it.uppercase()
                }
            } else {
                rest.replaceFirstChar { it.lowercase() }
            }
        val sentence = "$start $ending".let { if (it.last() in ".!?") it else "$it." }
        return sentence to ending
    }

    /** Short, praises nothing, and the ending reuses a topic word of the [manual] sentences it was given. */
    fun fits(
        ending: String,
        text: String,
        manual: String,
    ): Boolean {
        // "It is the first step in the sequence" shares words with any manual; only topic words count.
        val manualWords = words(manual).map { it.take(STEM) }.toSet() - GENERIC
        val grounded = words(ending).any { it.take(STEM) in manualWords }
        return text.split(' ').size <= MAX_WORDS && !CoachGuard.praises(text) && grounded
    }

    /** Up to two of [sentences] that share the most words with [text]. */
    fun about(
        sentences: List<String>,
        text: String,
    ): String {
        val keys = words(text).toSet()
        return sentences
            .sortedByDescending { s -> keys.count { it in s.lowercase() } }
            .take(SENTENCES)
            .joinToString(" ")
    }

    private fun unquoted(text: String): String = text.filterNot { it in QUOTES }

    private fun words(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= MIN_WORD }
}
