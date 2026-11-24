package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator

@Composable
internal actual fun rememberPlatformHaptics(): Haptics = remember { UIKitHaptics() }

/**
 * The Taptic Engine through UIKit's feedback generators. They are prepared up front and again after
 * each use, so a buzz comes without the engine's warm-up delay. They do not depend on the ringer:
 * they work with the silent switch on (unless System Haptics is off in the iPhone's settings).
 */
private class UIKitHaptics : Haptics {
    private val notification = UINotificationFeedbackGenerator()
    private val light = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val selection = UISelectionFeedbackGenerator()

    init {
        notification.prepare()
        light.prepare()
        medium.prepare()
        selection.prepare()
    }

    override fun perform(haptic: Haptic) {
        when (haptic) {
            Haptic.Success -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            Haptic.Warning -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
            Haptic.Failure -> notify(UINotificationFeedbackType.UINotificationFeedbackTypeError)
            Haptic.Light -> light.impactOccurred().also { light.prepare() }
            Haptic.Medium -> medium.impactOccurred().also { medium.prepare() }
            Haptic.Selection -> selection.selectionChanged().also { selection.prepare() }
        }
    }

    private fun notify(type: UINotificationFeedbackType) {
        notification.notificationOccurred(type)
        notification.prepare()
    }
}
