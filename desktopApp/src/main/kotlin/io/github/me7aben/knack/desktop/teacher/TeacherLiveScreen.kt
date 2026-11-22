package io.github.me7aben.knack.desktop.teacher

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.me7aben.knack.desktop.live.LiveServer
import io.github.me7aben.knack.desktop.live.localNetworkAddresses
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.ui.live.LiveRoomPanel
import io.github.me7aben.knack.ui.live.RoomParticipant
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.IOException

/**
 * The teacher's live room: opens the server while it is on screen and closes it when it leaves, so
 * nothing listens on the network unless the teacher asked for it.
 */
@Composable
fun TeacherLiveScreen(modifier: Modifier = Modifier) {
    val server = remember { LiveServer() }
    var port by remember { mutableStateOf<Int?>(null) }
    val address = remember { localNetworkAddresses().firstOrNull() }
    val participants by server.participants.collectAsState()
    val log by server.log.collectAsState()

    LaunchedEffect(server) {
        port =
            try {
                server.start()
            } catch (_: IOException) {
                null // Port busy or no network: the panel still shows the code, without a join link.
            }
    }
    DisposableEffect(server) { onDispose { server.close() } }

    val currentPort = port
    val joinUri =
        if (address != null &&
            currentPort != null
        ) {
            JoinLink(address, currentPort, server.room).toUri()
        } else {
            null
        }
    KnackTheme {
        Surface(modifier.fillMaxSize()) {
            LiveRoomPanel(
                room = server.room.digits,
                joinUri = joinUri,
                address = address?.let { host -> currentPort?.let { "$host:$it" } },
                participants = participants.map { RoomParticipant(it.id, it.name, it.roundTripMillis) },
                log = log,
                onPingAll = server::pingAll,
            )
        }
    }
}
