package io.github.me7aben.knack.coach

/** The prompt a model gets for [MistakeFacts]: the facts, and strict rules about what to write. */
object CoachPrompt {
    /** Longest hint the model is asked for; [CoachGuard] allows a little more. */
    const val TARGET_WORDS = 25

    fun build(facts: MistakeFacts): String =
        buildString {
            appendLine("You are a calm, friendly workshop coach inside a hands-on practice app.")
            appendLine("A trainee just made a mistake. The app already checked the answer; these facts are certain:")
            appendLine("- Procedure: ${facts.procedure}")
            appendLine("- Step: ${facts.instruction}")
            appendLine("- Safety-critical step: ${if (facts.critical) "yes" else "no"}")
            appendLine("- Wrong attempts on this step: ${facts.attempt}")
            whatIsWrong(facts)?.let { appendLine("- What is wrong: $it") }
            if (facts.wrongPlaces.isNotEmpty()) appendLine("- Wrong spots now: ${facts.wrongPlaces.joinToString("; ")}")
            facts.reference?.let { appendLine("- Reference from the procedure author (true): $it") }
            appendLine("- The trainee already reads this line on screen: \"${facts.explanation}\"")
            appendLine()
            appendLine("Write ONE hint of at most $TARGET_WORDS words in ${languageName(facts.language)}.")
            mustMention(facts)?.let { appendLine("Name $it in the hint.") }
            if (facts.wrongItems.size >
                1
            ) {
                appendLine("Start with \"${facts.wrongItems.first()}\", the first one to fix.")
            }
            appendLine("Do NOT repeat or rephrase the line they already read: add something new, like what to look at")
            appendLine("first or a clue taken from the reference.")
            appendLine(
                "Use ONLY the facts and the reference above. Do not state any other rule or fact about the procedure.",
            )
            appendLine("Never say that something is correct.")
            appendLine("Point the trainee in the right direction without giving away the full answer.")
            if (facts.critical) appendLine("Say briefly why this matters for safety.")
            if (facts.attempt >= 2) appendLine("They already tried more than once: be a bit more concrete.")
            appendLine("Do not say anything else is wrong. No greeting, no emojis, no quotes, no lists.")
        }

    private fun whatIsWrong(facts: MistakeFacts): String? =
        when (facts.direction) {
            Direction.ValueTooLow -> "the value is too low"
            Direction.ValueTooHigh -> "the value is too high"
            Direction.ReleasedTooEarly -> "they released too early"
            Direction.ReleasedTooLate -> "they released too late"
            null ->
                facts.wrongItems.takeIf { it.isNotEmpty() }?.joinToString(
                    ", ",
                    postfix = " (in the wrong place or missing)",
                )
        }

    private fun mustMention(facts: MistakeFacts): String? =
        when {
            facts.direction != null -> "which way to adjust"
            facts.wrongItems.size == 1 -> "\"${facts.wrongItems.single()}\""
            facts.wrongItems.isNotEmpty() -> "at least one of: ${facts.wrongItems.joinToString(", ") { "\"$it\"" }}"
            else -> null
        }

    private fun languageName(language: String): String = if (language == "es") "Spanish" else "English"
}
