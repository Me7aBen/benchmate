package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

private object JvmSettingsStore : SettingsStore {
    private val prefs = Preferences.userRoot().node("io/github/me7aben/knack")

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = prefs.getBoolean(key, default)

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) = prefs.putBoolean(key, value)
}

@Composable
internal actual fun rememberSettingsStore(): SettingsStore = remember { JvmSettingsStore }
