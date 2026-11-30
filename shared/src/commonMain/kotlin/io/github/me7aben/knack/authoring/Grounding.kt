package io.github.me7aben.knack.authoring

/**
 * Tells whether a draft step comes from the manual: enough of its longer words (in English or in
 * Spanish, whichever the manual is written in) appear in the manual's text. A model that drifts
 * into another topic writes steps whose words are not in the manual, and those are dropped.
 */
class Grounding(
    manual: String,
) {
    private val vocabulary: Set<String> = words(manual).toSet()

    fun covers(step: DraftStep): Boolean {
        val texts = listOf(step.instruction) + step.items
        return share(texts.map { it.en }) >= MIN_SHARE || share(texts.mapNotNull { it.es }) >= MIN_SHARE
    }

    /** The share of the longer words of [texts] found in the manual; 1 when there are none. */
    private fun share(texts: List<String>): Double {
        val words = texts.flatMap(::words)
        if (words.isEmpty()) return 1.0
        return words.count { it in vocabulary || it.stem() in stems }.toDouble() / words.size
    }

    private val stems: Set<String> = vocabulary.mapTo(mutableSetOf()) { it.stem() }

    private companion object {
        /** At least this share of a step's words must be in the manual. */
        const val MIN_SHARE = 0.4

        /** Shorter words ("the", "con", "and") say nothing about the topic. */
        const val MIN_WORD = 4

        const val STEM = 5

        fun words(text: String): List<String> =
            text
                .lowercase()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= MIN_WORD }

        /** A crude stem, so "probes" and "probe", "conecta" and "conectar" match. */
        fun String.stem(): String = take(STEM)
    }
}
