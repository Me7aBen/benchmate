package io.github.me7aben.knack.ui.feedback

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun rememberPlatformHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { ViewHaptics(view) }
}

/**
 * Haptics through the view, which needs no permission: confirm and reject on Android 11 and later,
 * the closest older constants before. A critical mistake adds a long press after the reject.
 */
private class ViewHaptics(
    private val view: View,
) : Haptics {
    override fun perform(haptic: Haptic) {
        view.performHapticFeedback(constantFor(haptic))
        if (haptic == Haptic.Failure) {
            view.postDelayed({ view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }, SECOND_BUZZ_MILLIS)
        }
    }
}

private const val SECOND_BUZZ_MILLIS = 160L

/** The view constant for a [Haptic] on API level [sdk]. */
internal fun constantFor(
    haptic: Haptic,
    sdk: Int = Build.VERSION.SDK_INT,
): Int =
    when (haptic) {
        Haptic.Success ->
            if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        Haptic.Warning, Haptic.Failure ->
            if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        Haptic.Light -> HapticFeedbackConstants.CLOCK_TICK
        Haptic.Medium -> HapticFeedbackConstants.CONTEXT_CLICK
        Haptic.Selection ->
            if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
    }
