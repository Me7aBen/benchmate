package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.me7aben.knack.coach.CoachHint
import io.github.me7aben.knack.coach.LocalHintCoach
import io.github.me7aben.knack.coach.checkedHint
import io.github.me7aben.knack.model.Step

/**
 * Asks the app's coach for a hint each time a mistake panel opens. The panel shows the rule-based
 * text at once; the hint replaces it when it arrives and passes the guard, and is dropped otherwise.
 */
@Composable
internal fun rememberCoachHint(
    session: PracticeSession,
    step: Step,
    language: String,
): CoachHint? {
    val coach = LocalHintCoach.current
    val facts = mistakeFactsFor(session, step, language)
    var hint by remember(session.stepFeedback) { mutableStateOf<CoachHint?>(null) }
    LaunchedEffect(session.stepFeedback) {
        hint = facts?.let { coach.checkedHint(it) }
    }
    return hint
}
