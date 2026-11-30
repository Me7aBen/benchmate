package io.github.me7aben.knack.coach

/**
 * Checks a model's hint against the engine's facts before the learner sees it. A hint is kept only
 * when it is short, plain text, does not copy the panel and talks about what the engine found: one
 * of the wrong elements, or, for a value, never the opposite direction. Anything else falls back to
 * the rule-based text, so a model that invents a mistake is never shown.
 */
object CoachGuard {
    /** Longest hint shown, in words. */
    const val MAX_WORDS = 40

    /** Shortest word of an element name that counts as naming it ("the", "de"… do not). */
    private const val MIN_KEY_WORD = 4

    /** The cleaned hint, or null when it must not be shown. */
    fun accept(
        facts: MistakeFacts,
        raw: String,
    ): String? {
        val text = clean(raw)
        val words = text.split(' ').count { it.isNotBlank() }
        val grounded =
            when {
                facts.direction != null -> !pointsTheWrongWay(text, facts.direction, facts.language)
                facts.wrongItems.isNotEmpty() -> facts.wrongItems.any { mentions(text, it) }
                else -> true
            }
        val safe = grounded && !repeats(text, facts.explanation) && !praises(text)
        return text.takeIf { it.isNotEmpty() && words <= MAX_WORDS && safe }
    }

    /**
     * True when the hint calls something right. The coach only speaks after a mistake, and a model
     * that praises an element can easily praise the wrong one, so such hints are dropped.
     */
    internal fun praises(text: String): Boolean {
        val normalized = " ${normalize(text)} "
        return PraiseWords.any { " $it " in normalized }
    }

    private val PraiseWords =
        listOf(
            "correct",
            "correctly",
            "well done",
            "good job",
            "perfect",
            "correcto",
            "correcta",
            "correctos",
            "correctas",
            "bien hecho",
            "muy bien",
            "perfecto",
            "perfecta",
        )

    /** Shortest sentence of the explanation that counts as copied when it shows up whole in the hint. */
    private const val MIN_COPIED = 12

    /** True when the hint copies a sentence the learner already reads on the panel. */
    internal fun repeats(
        text: String,
        explanation: String,
    ): Boolean {
        val hint = normalize(text)
        return explanation
            .split('.', '\n')
            .map(::normalize)
            .any { it.length >= MIN_COPIED && it in hint }
    }

    /** One line of plain text: no markdown marks, no wrapping quotes, single spaces. */
    internal fun clean(raw: String): String =
        raw
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('"', '\'', '“', '”', '«', '»')
            .trim()

    /** True when [text] has the whole [name] or one of its longer words. */
    internal fun mentions(
        text: String,
        name: String,
    ): Boolean {
        val haystack = normalize(text)
        val needle = normalize(name)
        if (needle.isNotEmpty() && needle in haystack) return true
        val words = haystack.split(' ').toSet()
        return needle.split(' ').any { it.length >= MIN_KEY_WORD && it in words }
    }

    /**
     * True when the hint only says to go the opposite way ("turn it down" when the value is too low).
     * A hint with no direction word at all (a rule of thumb, a reference) is fine.
     */
    private fun pointsTheWrongWay(
        text: String,
        direction: Direction,
        language: String,
    ): Boolean {
        val words = normalize(text).split(' ').toSet()
        val table = DirectionWords.getValue(language.takeIf { it == "es" } ?: "en")
        val right = table.getValue(direction).any { it in words }
        val wrong = table.getValue(Opposite.getValue(direction)).any { it in words }
        return wrong && !right
    }

    private val Opposite =
        mapOf(
            Direction.ValueTooLow to Direction.ValueTooHigh,
            Direction.ValueTooHigh to Direction.ValueTooLow,
            Direction.ReleasedTooEarly to Direction.ReleasedTooLate,
            Direction.ReleasedTooLate to Direction.ReleasedTooEarly,
        )

    /** Lowercase, accents removed, letters and digits only, single spaces. */
    internal fun normalize(text: String): String =
        text
            .lowercase()
            .map { Accents[it] ?: it }
            .joinToString("")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    private val Accents = mapOf('á' to 'a', 'é' to 'e', 'í' to 'i', 'ó' to 'o', 'ú' to 'u', 'ü' to 'u', 'ñ' to 'n')

    /** Words that say which way to go, after [normalize]. */
    private val DirectionWords: Map<String, Map<Direction, Set<String>>> =
        mapOf(
            "en" to
                mapOf(
                    Direction.ValueTooLow to
                        setOf(
                            "low",
                            "lower",
                            "higher",
                            "more",
                            "raise",
                            "increase",
                            "up",
                            "short",
                        ),
                    Direction.ValueTooHigh to setOf("high", "lower", "less", "reduce", "decrease", "down"),
                    Direction.ReleasedTooEarly to setOf("early", "longer", "wait", "keep", "hold", "soon"),
                    Direction.ReleasedTooLate to setOf("late", "sooner", "earlier", "release", "let"),
                ),
            "es" to
                mapOf(
                    Direction.ValueTooLow to
                        setOf("bajo", "baja", "sube", "subir", "aumenta", "aumentar", "mas", "falta"),
                    Direction.ValueTooHigh to
                        setOf("alto", "alta", "bajar", "bajalo", "reduce", "reducir", "menos", "pasaste"),
                    Direction.ReleasedTooEarly to setOf("pronto", "temprano", "manten", "espera", "tiempo"),
                    Direction.ReleasedTooLate to setOf("tarde", "suelta", "soltar", "antes"),
                ),
        )
}
