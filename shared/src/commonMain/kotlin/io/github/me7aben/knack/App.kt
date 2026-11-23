package io.github.me7aben.knack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.app_name
import io.github.me7aben.knack.resources.app_tagline
import io.github.me7aben.knack.ui.feedback.ProvideFeedback
import io.github.me7aben.knack.ui.feedback.SoundToggle
import io.github.me7aben.knack.ui.feedback.rememberSoundMuted
import io.github.me7aben.knack.ui.live.JoinLiveCard
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/** Root composable shared by every platform. */
@Composable
fun App() {
    val (soundMuted, setSoundMuted) = rememberSoundMuted()
    val scope = rememberCoroutineScope()
    val liveClient = remember(scope) { LiveClient(scope) }
    DisposableEffect(liveClient) { onDispose { liveClient.leave() } }
    KnackTheme {
        ProvideFeedback(muted = soundMuted) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier =
                        Modifier
                            .safeContentPadding()
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.displayMedium)
                    Text(
                        stringResource(Res.string.app_tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(currentPlatform().name, style = MaterialTheme.typography.labelMedium)
                    SoundToggle(soundMuted, setSoundMuted)
                    Spacer(Modifier.height(24.dp))
                    // Optional: practice never depends on the teacher's server.
                    JoinLiveCard(liveClient, Modifier.widthIn(max = 480.dp))
                }
            }
        }
    }
}
