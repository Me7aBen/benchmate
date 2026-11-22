package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.rememberBuddyState

/** The bench buddy in the sandbox header, reacting to every feedback event of the cards below. */
@Composable
internal fun BuddyBadge() {
    val state by rememberBuddyState()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BenchBuddy(
            state,
            Modifier.size(width = 80.dp, height = 96.dp).testTag("buddy"),
            contentDescription = "Bench buddy",
        )
        Column {
            Text(
                state.mood.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("buddy-mood"),
            )
            Text(
                "Streak ${state.streak}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
