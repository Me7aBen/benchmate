package io.github.me7aben.knack.scoring

/**
 * How a result is shown. Grading scales differ by country, so the score stores a neutral percentage and
 * the teacher (or the device locale) picks the scale.
 */
enum class GradeScale {
    /** "85%". */
    Percent,

    /** 0–20, used in Peru, France, Portugal and others: "17/20". */
    Twenty,

    /** A–F, common in the United States: A >= 90, B >= 80, C >= 70, D >= 60, else F. */
    Letter,
    ;

    /** [percent] (0–100) written in this scale. */
    fun format(percent: Int): String {
        val p = percent.coerceIn(0, MAX_PERCENT)
        return when (this) {
            Percent -> "$p%"
            Twenty -> "${(p * TWENTY + HALF_PERCENT) / MAX_PERCENT}/$TWENTY"
            Letter -> letter(p)
        }
    }

    private fun letter(percent: Int): String =
        when {
            percent >= A_FROM -> "A"
            percent >= B_FROM -> "B"
            percent >= C_FROM -> "C"
            percent >= D_FROM -> "D"
            else -> "F"
        }

    private companion object {
        const val MAX_PERCENT = 100
        const val TWENTY = 20
        const val HALF_PERCENT = 50
        const val A_FROM = 90
        const val B_FROM = 80
        const val C_FROM = 70
        const val D_FROM = 60
    }
}
