package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** A tiny key-value store for user settings (SharedPreferences, NSUserDefaults or java.util.prefs). */
internal interface SettingsStore {
    fun getBoolean(
        key: String,
        default: Boolean,
    ): Boolean

    fun putBoolean(
        key: String,
        value: Boolean,
    )
}

/** The platform settings store. */
@Composable
internal expect fun rememberSettingsStore(): SettingsStore

internal const val SOUND_MUTED_KEY = "feedback.soundMuted"

/** The "sound muted" setting, read from and written to [store]. Sounds are on by default. */
internal class SoundMutedSetting(
    private val store: SettingsStore,
) {
    val state: MutableState<Boolean> = mutableStateOf(store.getBoolean(SOUND_MUTED_KEY, false))

    fun set(muted: Boolean) {
        state.value = muted
        store.putBoolean(SOUND_MUTED_KEY, muted)
    }
}

/**
 * Whether the user muted the feedback sounds, kept across launches. Pair it with [SoundToggle] and
 * pass the value to [ProvideFeedback].
 */
@Composable
fun rememberSoundMuted(): Pair<Boolean, (Boolean) -> Unit> {
    val store = rememberSettingsStore()
    val setting = remember(store) { SoundMutedSetting(store) }
    return setting.state.value to setting::set
}
