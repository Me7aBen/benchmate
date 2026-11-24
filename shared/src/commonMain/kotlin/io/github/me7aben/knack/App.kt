package io.github.me7aben.knack

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.nav_practice
import io.github.me7aben.knack.resources.nav_progress
import io.github.me7aben.knack.resources.nav_settings
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.feedback.ProvideFeedback
import io.github.me7aben.knack.ui.feedback.SoundToggle
import io.github.me7aben.knack.ui.feedback.rememberSoundMuted
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.live.JoinLiveCard
import io.github.me7aben.knack.ui.nav.BackStack
import io.github.me7aben.knack.ui.nav.KitNotices
import io.github.me7aben.knack.ui.nav.PracticeRoute
import io.github.me7aben.knack.ui.nav.ResultRoute
import io.github.me7aben.knack.ui.nav.Screen
import io.github.me7aben.knack.ui.nav.card
import io.github.me7aben.knack.ui.system.AppSettings
import io.github.me7aben.knack.ui.system.ProgressScreen
import io.github.me7aben.knack.ui.system.SettingsScreen
import io.github.me7aben.knack.ui.theme.BenchNavBar
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.NavItem
import org.jetbrains.compose.resources.stringResource

private enum class Tab { Practice, Progress, Settings }

private const val DAYS_IN_WEEK = 7

/** Root composable shared by every platform: the bundled kits, the back stack and the screens. */
@Composable
fun App() {
    val (soundMuted, setSoundMuted) = rememberSoundMuted()
    val backStack = remember { BackStack() }
    // Kept for this run only; nothing in the app stores settings yet.
    var settings by remember { mutableStateOf(AppSettings()) }
    var kits by remember { mutableStateOf<List<KitState>?>(null) }
    LaunchedEffect(Unit) { kits = BundledKits.all.map { BundledKits.load(it) } }
    KnackTheme {
        ProvideFeedback(muted = soundMuted, vibrate = settings.vibration) {
            val ready = kits.orEmpty().filterIsInstance<KitState.Ready>()
            when (val screen = backStack.current) {
                Screen.Home -> Home(kits, settings, { settings = it }, soundMuted, setSoundMuted, backStack)
                is Screen.Practice -> {
                    val kit = ready.firstOrNull { it.kit.id == screen.kitId }
                    if (kit == null) {
                        LaunchedEffect(screen) { backStack.reset() }
                    } else {
                        PracticeRoute(screen, kit, soundMuted, setSoundMuted, backStack)
                    }
                }
                is Screen.Result -> ResultRoute(screen, settings.gradeScale, backStack)
            }
        }
    }
}

/** The tabs: the catalog of bundled kits, progress and settings. */
@Composable
private fun Home(
    kits: List<KitState>?,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    soundMuted: Boolean,
    setSoundMuted: (Boolean) -> Unit,
    backStack: BackStack,
) {
    val scope = rememberCoroutineScope()
    val liveClient = remember(scope) { LiveClient(scope) }
    DisposableEffect(liveClient) { onDispose { liveClient.leave() } }
    var tab by rememberSaveable { mutableStateOf(Tab.Practice) }
    var showLive by remember { mutableStateOf(false) }
    val ready = kits.orEmpty().filterIsInstance<KitState.Ready>()
    Column(Modifier.fillMaxSize()) {
        val screen = Modifier.weight(1f)
        when (tab) {
            Tab.Practice ->
                CatalogScreen(
                    kits = ready.map { it.card() },
                    onPractice = { backStack.push(Screen.Practice(it.id, Mode.Practice)) },
                    onExam = { backStack.push(Screen.Practice(it.id, Mode.Exam)) },
                    onJoinLive = { showLive = !showLive },
                    modifier = screen,
                    showBuddy = settings.showCharacter,
                    barAction = { SoundToggle(soundMuted, setSoundMuted) },
                    // Optional: practice never depends on the teacher's server.
                    liveClass =
                        if (showLive) {
                            { JoinLiveCard(liveClient, Modifier.widthIn(max = 520.dp)) }
                        } else {
                            null
                        },
                    notice = { KitNotices(kits) },
                )
            Tab.Progress ->
                ProgressScreen(
                    streakDays = 0,
                    bestStreak = 0,
                    week = List(DAYS_IN_WEEK) { false },
                    kits = emptyList(),
                    modifier = screen,
                    showBuddy = settings.showCharacter,
                )
            Tab.Settings -> SettingsTab(settings, onSettingsChange, soundMuted, setSoundMuted, screen)
        }
        BenchNavBar(
            listOf(
                NavItem(Tab.Practice, stringResource(Res.string.nav_practice)),
                NavItem(Tab.Progress, stringResource(Res.string.nav_progress)),
                NavItem(Tab.Settings, stringResource(Res.string.nav_settings)),
            ),
            selected = tab,
            onSelect = { tab = it },
        )
    }
}

/** Settings, with Sound bound to the persisted mute; the rest lives in memory for now. */
@Composable
private fun SettingsTab(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    soundMuted: Boolean,
    setSoundMuted: (Boolean) -> Unit,
    modifier: Modifier,
) {
    SettingsScreen(
        settings.copy(sound = !soundMuted),
        {
            if (it.sound == soundMuted) setSoundMuted(!it.sound)
            onChange(it)
        },
        onImportKit = {},
        modifier = modifier,
    )
}
