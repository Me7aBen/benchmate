package io.github.me7aben.knack.ui.feedback

import android.view.HapticFeedbackConstants
import kotlin.test.Test
import kotlin.test.assertEquals

class HapticsAndroidTest {
    @Test
    fun verdictsUseConfirmAndRejectFromAndroid11() {
        assertEquals(HapticFeedbackConstants.CONFIRM, constantFor(Haptic.Success, ANDROID_11))
        assertEquals(HapticFeedbackConstants.REJECT, constantFor(Haptic.Warning, ANDROID_11))
        assertEquals(HapticFeedbackConstants.REJECT, constantFor(Haptic.Failure, ANDROID_11))
    }

    @Test
    fun olderVersionsFallBackToConstantsThatExist() {
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, constantFor(Haptic.Success, ANDROID_8))
        assertEquals(HapticFeedbackConstants.LONG_PRESS, constantFor(Haptic.Warning, ANDROID_8))
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, constantFor(Haptic.Selection, ANDROID_8))
        assertEquals(HapticFeedbackConstants.SEGMENT_TICK, constantFor(Haptic.Selection, ANDROID_14))
    }

    private companion object {
        const val ANDROID_8 = 26
        const val ANDROID_11 = 30
        const val ANDROID_14 = 34
    }
}
