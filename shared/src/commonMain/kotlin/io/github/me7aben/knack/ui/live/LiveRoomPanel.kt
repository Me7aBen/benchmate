package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.live_address
import io.github.me7aben.knack.resources.live_menu_room
import io.github.me7aben.knack.resources.live_menu_teacher
import io.github.me7aben.knack.resources.live_no_network
import io.github.me7aben.knack.resources.live_participants
import io.github.me7aben.knack.resources.live_ping_all
import io.github.me7aben.knack.resources.live_room_code
import io.github.me7aben.knack.resources.live_scan
import io.github.me7aben.knack.resources.live_waiting_students
import io.github.me7aben.knack.resources.live_window_title
import org.jetbrains.compose.resources.stringResource

/** Someone in the teacher's room, as the panel shows them. */
@Immutable
data class RoomParticipant(
    val id: String,
    val name: String,
    val roundTripMillis: Long? = null,
)

private const val LOG_LINES = 12
private val CodeLetterSpacing = 6.sp

/**
 * The teacher's view of the live room: the code and address to share, a QR code with the join link,
 * who is in the room (with the round trip of their last answer) and a short log. Pure UI: the server
 * that feeds it lives in the desktop app.
 */
@Composable
fun LiveRoomPanel(
    room: String,
    joinUri: String?,
    address: String?,
    participants: List<RoomParticipant>,
    log: List<String>,
    onPingAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.live_room_code), style = MaterialTheme.typography.titleMedium)
            Text(
                room,
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = CodeLetterSpacing),
                modifier = Modifier.testTag("live-room-code"),
            )
            Text(
                address?.let { stringResource(Res.string.live_address) + ": " + it }
                    ?: stringResource(Res.string.live_no_network),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (joinUri != null) {
                // White behind the code in both themes: phone cameras read dark-on-light best.
                Surface(color = Color.White, shape = MaterialTheme.shapes.medium) {
                    Image(
                        rememberQrCodePainter(joinUri),
                        contentDescription = joinUri,
                        modifier = Modifier.padding(12.dp).size(220.dp),
                    )
                }
                Text(stringResource(Res.string.live_scan), style = MaterialTheme.typography.labelLarge)
            }
        }
        Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.live_participants, participants.size),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("live-count"),
            )
            if (participants.isEmpty()) {
                Text(
                    stringResource(Res.string.live_waiting_students),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            participants.forEach { ParticipantRow(it) }
            Button(
                onClick = onPingAll,
                enabled = participants.isNotEmpty(),
                modifier = Modifier.testTag("live-ping-all"),
            ) {
                Text(stringResource(Res.string.live_ping_all))
            }
            HorizontalDivider()
            log.takeLast(LOG_LINES).forEach {
                Text(it, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
            }
        }
    }
}

@Composable
private fun ParticipantRow(participant: RoomParticipant) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(participant.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            participant.roundTripMillis?.let { "$it ms" } ?: "—",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Localized labels the desktop app needs around the panel (its menu and window title). */
object LiveRoomTexts {
    val menu: String
        @Composable get() = stringResource(Res.string.live_menu_teacher)

    val menuItem: String
        @Composable get() = stringResource(Res.string.live_menu_room)

    val windowTitle: String
        @Composable get() = stringResource(Res.string.live_window_title)
}
