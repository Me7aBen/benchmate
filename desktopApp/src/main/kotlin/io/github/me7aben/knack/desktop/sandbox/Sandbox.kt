package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.ProvideFeedback
import io.github.me7aben.knack.ui.feedback.SoundToggle
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderList
import io.github.me7aben.knack.ui.interaction.TapMode
import io.github.me7aben.knack.ui.interaction.TapZoneImage
import io.github.me7aben.knack.ui.kit.BENT_PIN_INDEX
import io.github.me7aben.knack.ui.kit.ConnectorPainter
import io.github.me7aben.knack.ui.kit.PinZones
import io.github.me7aben.knack.ui.kit.T568B
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val CRITICAL_FLASH_MILLIS = 700L

/**
 * Developer screen to try the interaction components with sample data, outside any procedure.
 * The checking logic here is throwaway: the real one will come from the engine.
 */
@Composable
internal fun Sandbox(
    initialDark: Boolean = false,
    initialMuted: Boolean = false,
) {
    var dark by remember { mutableStateOf(initialDark) }
    var muted by remember { mutableStateOf(initialMuted) }
    KnackTheme(darkTheme = dark) {
        ProvideFeedback(muted = muted) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column {
                    // The header stays put, so the buddy is in view while any card below is used.
                    Header(dark, { dark = it }, muted, { muted = it })
                    SandboxCards()
                }
            }
        }
    }
}

@Composable
private fun SandboxCards() {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OrderDemo(Modifier.weight(1f))
            FindFaultDemo(Modifier.weight(1f))
            SequenceDemo(Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ClassifyDemo(Modifier.weight(1f))
            PlaceDemo(Modifier.weight(1f))
            SetValueDemo(Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HoldDemo(Modifier.weight(1f))
            ChecklistDemo(Modifier.weight(1f))
            FeedbackDemo(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Header(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    muted: Boolean,
    onMutedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BuddyBadge()
        Text("Benchmate sandbox", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        SoundToggle(muted, onMutedChange, Modifier.testTag("sound"))
        Text("Dark", style = MaterialTheme.typography.labelLarge)
        Switch(checked = dark, onCheckedChange = onDarkChange, modifier = Modifier.testTag("dark"))
    }
}

@Composable
internal fun DemoCard(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
internal fun Status(
    text: String,
    tag: String,
) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag(tag))
}

@Composable
private fun OrderDemo(modifier: Modifier = Modifier) {
    var seed by remember { mutableIntStateOf(1) }
    val items = remember(seed) { T568B.items.shuffled(Random(seed)) }
    var order by remember(items) { mutableStateOf(items.map { it.id }) }
    var marks by remember(items) { mutableStateOf(emptyMap<String, Mark>()) }
    val inPlace = order.indices.count { order[it] == T568B.ids[it] }

    DemoCard("Order · T568B", "Long-press a wire and drag it. Pin 1 at the top.", modifier) {
        OrderList(
            items = items,
            onOrderChanged = {
                order = it
                marks = emptyMap()
            },
            marks = marks,
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).testTag("order"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    marks =
                        order.withIndex().associate { (i, id) ->
                            id to if (id == T568B.ids[i]) Mark.Correct else Mark.Wrong
                        }
                },
                modifier = Modifier.testTag("order-check"),
            ) { Text("Check") }
            OutlinedButton(onClick = { seed++ }) { Text("Shuffle") }
        }
        Status(if (marks.isEmpty()) "Not checked" else "$inPlace / ${T568B.ids.size} in place", "order-status")
    }
}

@Composable
private fun FindFaultDemo(modifier: Modifier = Modifier) {
    val painter = remember { ConnectorPainter(T568B.colors, bentPin = BENT_PIN_INDEX) }
    var marks by remember { mutableStateOf(emptyMap<String, Mark>()) }
    var showZones by remember { mutableStateOf(false) }
    val bentId = (BENT_PIN_INDEX + 1).toString()

    DemoCard("Tap the zone", "One contact is bent. Tap it.", modifier) {
        TapZoneImage(
            painter = painter,
            zones = PinZones,
            onZoneTapped = { id -> marks = mapOf(id to if (id == bentId) Mark.Correct else Mark.Critical) },
            marks = marks,
            showZones = showZones,
            contentDescription = "RJ45 plug, front view",
            modifier = Modifier.fillMaxWidth().testTag("fault"),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = showZones, onCheckedChange = { showZones = it })
            Text("Show zones", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { marks = emptyMap() }) { Text("Reset") }
        }
        val status =
            when (marks.values.firstOrNull()) {
                Mark.Correct -> "Found it: contact $bentId"
                Mark.Critical -> "Not that one (contact ${marks.keys.first()})"
                else -> "Waiting for a tap"
            }
        Status(status, "fault-status")
    }
}

@Composable
private fun SequenceDemo(modifier: Modifier = Modifier) {
    val painter = remember { ConnectorPainter(T568B.colors) }
    var path by remember { mutableStateOf(emptyList<String>()) }
    var marks by remember { mutableStateOf(emptyMap<String, Mark>()) }
    val expected = PinZones.map { it.id }

    LaunchedEffect(marks) {
        if (Mark.Critical in marks.values) {
            delay(CRITICAL_FLASH_MILLIS)
            marks = marks.filterValues { it != Mark.Critical }
        }
    }

    DemoCard("Tap in sequence", "Tap the contacts from pin 1 to pin 8.", modifier) {
        TapZoneImage(
            painter = painter,
            zones = PinZones,
            onZoneTapped = { id ->
                when {
                    id in path || path.size == expected.size -> Unit
                    id == expected[path.size] -> {
                        path = path + id
                        marks = marks + (id to Mark.Correct)
                    }
                    else -> marks = marks + (id to Mark.Critical)
                }
            },
            mode = TapMode.Sequence,
            path = path,
            marks = marks,
            contentDescription = "RJ45 plug, front view",
            modifier = Modifier.fillMaxWidth().testTag("sequence"),
        )
        OutlinedButton(onClick = {
            path = emptyList()
            marks = emptyMap()
        }) { Text("Reset") }
        val status = if (path.size == expected.size) "Sequence complete" else "${path.size} / ${expected.size}"
        Status(status, "sequence-status")
    }
}
