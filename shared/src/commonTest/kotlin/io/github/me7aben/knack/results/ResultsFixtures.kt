package io.github.me7aben.knack.results

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.model.LocalizedText

/** Fixed attempts for the export tests. Times are real epoch millis so the timestamps read naturally. */
object ResultsFixtures {
    /** 2026-11-23T14:00:00.000Z. */
    const val T0 = 1_795_442_400_000L

    /** Two steps: order (with a hint) and tap. */
    val procedure =
        Fixtures
            .procedure(steps = listOf(Fixtures.order, Fixtures.tapZone))
            .copy(id = "rj45-t568b", title = LocalizedText("Crimp an RJ45 cable", "Ponchar un cable RJ45"))

    /** Hint on the first step, one wrong answer, then right; the second step right. */
    fun hintAndMistake(
        start: Long = T0,
        mode: Mode = Mode.Practice,
    ): PracticeState {
        var s = Engine.reduce(Engine.newPractice(procedure, mode), PracticeAction.Start(start))
        s = Engine.reduce(s, PracticeAction.ShowHint(start + 4_000))
        s = Engine.reduce(s, PracticeAction.Submit("order", Answer.Ordered(listOf("c", "a", "b")), start + 9_500))
        s = Engine.reduce(s, PracticeAction.Submit("order", Answer.Ordered(listOf("a", "b", "c")), start + 15_250))
        return Engine.reduce(s, PracticeAction.Submit("tap", Answer.Tapped("fault"), start + 21_000))
    }

    /** Both steps right at the first try. */
    fun clean(start: Long = T0): PracticeState {
        var s = Engine.reduce(Engine.newPractice(procedure), PracticeAction.Start(start))
        s = Engine.reduce(s, PracticeAction.Submit("order", Answer.Ordered(listOf("a", "b", "c")), start + 6_000))
        return Engine.reduce(s, PracticeAction.Submit("tap", Answer.Tapped("fault"), start + 10_000))
    }
}
