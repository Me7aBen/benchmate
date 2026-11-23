package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.critical_do
import io.github.me7aben.knack.resources.critical_title
import io.github.me7aben.knack.resources.critical_what
import io.github.me7aben.knack.resources.critical_why
import io.github.me7aben.knack.resources.mistake_do_hold
import io.github.me7aben.knack.resources.mistake_do_items
import io.github.me7aben.knack.resources.mistake_do_tap
import io.github.me7aben.knack.resources.mistake_do_value
import io.github.me7aben.knack.resources.mistake_not_quite
import io.github.me7aben.knack.resources.mistake_too_high
import io.github.me7aben.knack.resources.mistake_too_low
import org.jetbrains.compose.resources.stringResource

/** The notice the step frame shows for the session's last answer, in the learner's [language]. */
@Composable
internal fun noticeFor(
    session: PracticeSession,
    step: Step,
    language: String,
): StepNotice {
    val mistake = session.mistake
    return when {
        mistake == null -> StepNotice.None
        session.criticalPause -> criticalNotice(mistake, step, language)
        else -> mistakeNotice(mistake, step, language)
    }
}

/** A critical mistake: what happened, why it matters (the step's hint) and the retry. */
@Composable
private fun criticalNotice(
    mistake: Mistake,
    step: Step,
    language: String,
) = StepNotice.Critical(
    title = stringResource(Res.string.critical_title),
    what = mistake.explain?.forLanguage(language) ?: stringResource(Res.string.critical_what),
    why = step.hint?.forLanguage(language) ?: stringResource(Res.string.critical_why),
    doThis = stringResource(Res.string.critical_do),
)

/** A common mistake: the package's explanation (or too low / too high) and what to do next. */
@Composable
private fun mistakeNotice(
    mistake: Mistake,
    step: Step,
    language: String,
): StepNotice {
    val delta = mistake.delta ?: 0.0
    val what =
        mistake.explain?.forLanguage(language) ?: stringResource(
            when {
                delta < 0 -> Res.string.mistake_too_low
                delta > 0 -> Res.string.mistake_too_high
                else -> Res.string.mistake_not_quite
            },
        )
    val doThis =
        when (step) {
            is Step.SetValue -> Res.string.mistake_do_value
            is Step.Hold -> Res.string.mistake_do_hold
            is Step.TapZone, is Step.TapSequence -> Res.string.mistake_do_tap
            is Step.Order, is Step.DragToTarget, is Step.Checklist -> Res.string.mistake_do_items
        }
    return StepNotice.Mistake(what, stringResource(doThis))
}
