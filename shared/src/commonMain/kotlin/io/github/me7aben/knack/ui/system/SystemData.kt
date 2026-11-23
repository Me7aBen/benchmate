package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Immutable

/** The best exam grade of one kit; null when it was never taken in exam mode. */
@Immutable
data class KitProgress(
    val id: String,
    val title: String,
    val bestPercent: Int?,
)

/** The app's own settings, as the screen shows and edits them. */
@Immutable
data class AppSettings(
    val language: String = "en",
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val reminder: Boolean = false,
    val reminderTime: String = "19:00",
    val showCharacter: Boolean = true,
)
