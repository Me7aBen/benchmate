package io.github.me7aben.knack.ui.learn

import androidx.compose.runtime.Immutable

// UI-only data for the learning flow (kit path, skills, recall questions). The engine does not
// model stages, skills or recall questions yet; these values are what the screens draw.

/** The stages of a kit, from a short read to the graded exam. */
enum class StageKind { Capsule, Watch, Guided, Solo, Exam }

/** Where the learner is on a stage. */
enum class StageStatus { Done, Current, Locked }

/** One row of the kit path. */
@Immutable
data class LearnStage(
    val kind: StageKind,
    val subtitle: String,
    val status: StageStatus,
)

/** A skill and how many of its last tries were done without help (0 to [SkillMeter.MAX]). */
@Immutable
data class SkillMeter(
    val name: String,
    val level: Int,
    val reviewDue: Boolean = false,
) {
    companion object {
        const val MAX = 4
    }
}

/** One answer of a recall question. */
@Immutable
data class RecallOption(
    val id: String,
    val label: String,
)
