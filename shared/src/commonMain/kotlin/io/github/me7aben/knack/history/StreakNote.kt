package io.github.me7aben.knack.history

/** What the buddy says about the streak when the learner opens the catalog. */
enum class StreakNote {
    /** Nothing finished yet, ever: one kit starts a streak. */
    Start,

    /** There was a streak, but it ended: a new one starts today. */
    Restart,

    /** The streak is alive from yesterday; practicing today keeps it. */
    KeepItAlive,

    /** Today already counts. */
    DoneToday,
    ;

    companion object {
        /** The note for [summary], worked out on [today]. */
        fun of(
            summary: ProgressSummary,
            today: LocalStamp,
        ): StreakNote {
            val practicedToday = summary.week[ProgressSummary.dayOfWeek(today.localDay)]
            return when {
                summary.streakDays > 0 && practicedToday -> DoneToday
                summary.streakDays > 0 -> KeepItAlive
                summary.bestStreak > 0 -> Restart
                else -> Start
            }
        }
    }
}
