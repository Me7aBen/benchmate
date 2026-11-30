package io.github.me7aben.knack.authoring

/** The prompt that turns a manual into an [AuthoringDraft]. The JSON shape itself goes in the response schema. */
object AuthoringPrompt {
    /** Longest manual text sent, in characters; longer text is cut at a paragraph. */
    const val MAX_MANUAL_CHARS = 20_000

    fun build(manual: String): String =
        buildString {
            Instructions.forEach(::appendLine)
            appendLine()
            appendLine("Manual:")
            appendLine("\"\"\"")
            appendLine(trimmed(manual))
            appendLine("\"\"\"")
        }

    private val Instructions =
        listOf(
            "You turn a technical procedure from a manual into a hands-on practice for trainees.",
            "Every step must be an action the trainee DOES on screen; there are no reading-only steps.",
            "Use only these step types:",
            "- \"order\": put 3 to 8 short items in the right order. List the items in the CORRECT order.",
            "- \"checklist\": check 2 to 6 things that must be ready or verified.",
            "- \"setValue\": set or read a number. target = the right value, tolerance = allowed error,",
            "  min and max = the ends of the dial (wider than the right value), unit.",
            "- \"hold\": keep pressing for holdSeconds, when timing matters.",
            "Rules:",
            "- 4 to 8 steps, in the order the procedure is done.",
            "- Cover every action and every number in the manual.",
            "- Every warning (\"never\", \"always\", \"first\") must appear in a step;",
            "  mark it critical when it is about safety.",
            "- Use ONLY facts written in the manual. Never invent values, tools or steps.",
            "- Mark a step critical only when a mistake there is a safety risk or ruins the work.",
            "- Each hint is one short sentence taken from the manual that helps without giving the answer.",
            "- Write every text in English (en) and Spanish (es, informal \"tú\").",
            "- Keep instructions under 15 words. Title under 6 words; summary is one sentence.",
        )

    /** The manual, cut at the last paragraph that fits in [MAX_MANUAL_CHARS]. */
    internal fun trimmed(manual: String): String {
        val text = manual.trim()
        if (text.length <= MAX_MANUAL_CHARS) return text
        val cut = text.take(MAX_MANUAL_CHARS)
        val paragraph = cut.lastIndexOf("\n\n")
        return if (paragraph > MAX_MANUAL_CHARS / 2) cut.take(paragraph) else cut
    }
}
