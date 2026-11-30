package io.github.me7aben.knack.coach

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CheckedHintTest {
    private val facts =
        MistakeFacts(
            procedure = "Crimp an RJ45 cable",
            instruction = "Put the wires in order",
            critical = false,
            attempt = 1,
            wrongItems = listOf("Blue"),
            explanation = "Position 4",
            language = "en",
        )

    @Test
    fun keepsAGroundedHintWithItsSource() =
        runTest {
            val coach = HintCoach { CoachHint("Check where the blue wire sits.", HintSource.OnDevice) }
            assertEquals(CoachHint("Check where the blue wire sits.", HintSource.OnDevice), coach.checkedHint(facts))
        }

    @Test
    fun failuresTimeoutsAndInventedMistakesGiveNull() =
        runTest {
            assertNull(HintCoach.None.checkedHint(facts))
            assertNull(HintCoach { error("offline") }.checkedHint(facts))
            assertNull(HintCoach { CoachHint("The brown pair is split.", HintSource.Cloud) }.checkedHint(facts))
            val slow =
                HintCoach {
                    delay(COACH_TIMEOUT_MILLIS * 2)
                    CoachHint("blue", HintSource.Cloud)
                }
            assertNull(slow.checkedHint(facts))
        }
}
