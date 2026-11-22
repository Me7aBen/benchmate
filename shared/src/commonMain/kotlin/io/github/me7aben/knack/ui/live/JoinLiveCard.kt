package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.live.LiveMessage
import io.github.me7aben.knack.live.LiveStatus
import io.github.me7aben.knack.live.MessageType
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.stringField
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.live_connected
import io.github.me7aben.knack.resources.live_connecting
import io.github.me7aben.knack.resources.live_default_name
import io.github.me7aben.knack.resources.live_hide
import io.github.me7aben.knack.resources.live_hint
import io.github.me7aben.knack.resources.live_host
import io.github.me7aben.knack.resources.live_idle
import io.github.me7aben.knack.resources.live_join
import io.github.me7aben.knack.resources.live_joined
import io.github.me7aben.knack.resources.live_leave
import io.github.me7aben.knack.resources.live_left
import io.github.me7aben.knack.resources.live_name
import io.github.me7aben.knack.resources.live_ping
import io.github.me7aben.knack.resources.live_ping_from
import io.github.me7aben.knack.resources.live_pong_from
import io.github.me7aben.knack.resources.live_port
import io.github.me7aben.knack.resources.live_retrying
import io.github.me7aben.knack.resources.live_room
import io.github.me7aben.knack.resources.live_show
import io.github.me7aben.knack.resources.live_title
import io.github.me7aben.knack.resources.live_wrong_room
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.stringResource

private const val RECENT_MESSAGES = 5

/**
 * The student's way into the teacher's live class. It starts folded: practice never needs it
 * (decision 22). A [link] (from the teacher's QR code) fills it in and joins right away.
 */
@Composable
fun JoinLiveCard(
    client: LiveClient,
    modifier: Modifier = Modifier,
    link: JoinLink? = null,
) {
    val status by client.status.collectAsState()
    var expanded by remember { mutableStateOf(link != null) }
    val form = remember(link) { JoinForm(link) }
    val recent = remember { mutableStateListOf<LiveMessage>() }
    val names = remember { mutableStateMapOf<String, String>() }
    val defaultName = stringResource(Res.string.live_default_name)

    LaunchedEffect(client) {
        client.messages.collect { message ->
            val payload = message.envelope.payload
            when (message.envelope.type) {
                // The welcome only teaches us who was already here; it is not worth a line.
                MessageType.WELCOME -> {
                    payload.members().forEach { (id, name) -> names[id] = name }
                    return@collect
                }
                MessageType.JOINED ->
                    payload.stringField("clientId")?.let { id ->
                        names[id] =
                            payload.stringField("name") ?: id
                    }
            }
            recent.add(0, message)
            while (recent.size > RECENT_MESSAGES) recent.removeAt(recent.lastIndex)
        }
    }
    LaunchedEffect(link) { link?.let { client.join(it, it.name ?: defaultName) } }

    Card(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.live_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("live-toggle")) {
                    Text(stringResource(if (expanded) Res.string.live_hide else Res.string.live_show))
                }
            }
            if (expanded) {
                JoinForm(form, status, onJoin = {
                    client.join(it, form.name.ifBlank { defaultName })
                }, onLeave = client::leave, onPing = { client.ping() })
                StatusLine(status)
                recent.forEach { MessageLine(it, names) }
            }
        }
    }
}

/** What the student typed; [link] is null until it makes a valid join link. */
private class JoinForm(
    link: JoinLink?,
) {
    var host by mutableStateOf(link?.host ?: "")
    var port by mutableStateOf((link?.port ?: JoinLink.DEFAULT_PORT).toString())
    var room by mutableStateOf(link?.room?.digits ?: "")
    var name by mutableStateOf(link?.name ?: "")

    val link: JoinLink?
        get() {
            val code = RoomCode.parse(room) ?: return null
            val number = port.toIntOrNull() ?: return null
            return if (JoinLink.isValidHost(host.trim())) JoinLink(host.trim(), number, code) else null
        }
}

@Composable
private fun JoinForm(
    form: JoinForm,
    status: LiveStatus,
    onJoin: (JoinLink) -> Unit,
    onLeave: () -> Unit,
    onPing: () -> Unit,
) {
    val active = status != LiveStatus.Idle && status != LiveStatus.WrongRoom
    Text(stringResource(Res.string.live_hint), style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = form.host,
        onValueChange = { form.host = it.trim() },
        label = { Text(stringResource(Res.string.live_host)) },
        singleLine = true,
        enabled = !active,
        modifier = Modifier.fillMaxWidth().testTag("live-host"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.port,
            onValueChange = { form.port = it.filter(Char::isDigit).take(MAX_PORT_DIGITS) },
            label = { Text(stringResource(Res.string.live_port)) },
            singleLine = true,
            enabled = !active,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = form.room,
            onValueChange = { form.room = it.filter { c -> c in '0'..'9' }.take(RoomCode.LENGTH) },
            label = { Text(stringResource(Res.string.live_room)) },
            singleLine = true,
            enabled = !active,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.weight(1f).testTag("live-room"),
        )
    }
    OutlinedTextField(
        value = form.name,
        onValueChange = { form.name = it.take(MAX_NAME) },
        label = { Text(stringResource(Res.string.live_name)) },
        singleLine = true,
        enabled = !active,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (active) {
            OutlinedButton(onClick = onLeave, modifier = Modifier.testTag("live-leave")) {
                Text(stringResource(Res.string.live_leave))
            }
        } else {
            val link = form.link
            Button(onClick = { link?.let(onJoin) }, enabled = link != null, modifier = Modifier.testTag("live-join")) {
                Text(stringResource(Res.string.live_join))
            }
        }
        if (status is LiveStatus.Connected) {
            OutlinedButton(onClick = onPing, modifier = Modifier.testTag("live-ping")) {
                Text(stringResource(Res.string.live_ping))
            }
        }
    }
}

private const val MAX_PORT_DIGITS = 5
private const val MAX_NAME = 40

@Composable
private fun StatusLine(status: LiveStatus) {
    val text =
        when (status) {
            LiveStatus.Idle -> stringResource(Res.string.live_idle)
            LiveStatus.Connecting -> stringResource(Res.string.live_connecting)
            is LiveStatus.Retrying -> stringResource(Res.string.live_retrying)
            is LiveStatus.Connected -> stringResource(Res.string.live_connected, status.clientId)
            LiveStatus.WrongRoom -> stringResource(Res.string.live_wrong_room)
        }
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("live-status"),
    )
}

@Composable
private fun MessageLine(
    message: LiveMessage,
    names: Map<String, String>,
) {
    val envelope = message.envelope
    val sender = envelope.from?.let { names[it] ?: it } ?: "?"
    val text =
        when (envelope.type) {
            MessageType.PING -> stringResource(Res.string.live_ping_from, sender)
            MessageType.PONG -> stringResource(Res.string.live_pong_from, sender, message.roundTripMillis ?: 0L)
            MessageType.JOINED -> stringResource(Res.string.live_joined, envelope.payload.stringField("name") ?: sender)
            MessageType.LEFT -> stringResource(Res.string.live_left)
            else -> envelope.type
        }
    Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("live-message"))
}

/** `(clientId, name)` of the `members` listed in a welcome payload. */
private fun JsonElement.members(): List<Pair<String, String>> {
    val list = (this as? JsonObject)?.get("members") as? JsonArray ?: return emptyList()
    return list.mapNotNull { member ->
        member.stringField("clientId")?.let { id ->
            id to
                (member.stringField("name") ?: id)
        }
    }
}
