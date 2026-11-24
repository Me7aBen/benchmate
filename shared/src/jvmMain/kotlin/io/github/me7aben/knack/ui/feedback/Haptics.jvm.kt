package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable

/** A desktop has no haptics. */
@Composable
internal actual fun rememberPlatformHaptics(): Haptics = NoHaptics
