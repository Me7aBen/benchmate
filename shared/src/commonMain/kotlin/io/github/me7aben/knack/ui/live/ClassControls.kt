package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.class_end
import io.github.me7aben.knack.resources.class_now
import io.github.me7aben.knack.resources.class_now_exam
import io.github.me7aben.knack.resources.class_results
import io.github.me7aben.knack.resources.class_start_exam
import io.github.me7aben.knack.resources.class_start_practice
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The teacher's controls under the room: pick a kit, send it to every phone as a practice or an exam,
 * and end the class once someone finished. [running] is the kit and mode last sent, if any.
 */
@Composable
fun ClassControls(
    kits: List<ClassKit>,
    selected: String?,
    onSelect: (String) -> Unit,
    onStart: (Mode) -> Unit,
    results: Int,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
    running: Pair<ClassKit, Mode>? = null,
) {
    val bench = KnackTheme.bench
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        running?.let { (kit, mode) ->
            Text(
                stringResource(if (mode == Mode.Exam) Res.string.class_now_exam else Res.string.class_now, kit.title) +
                    " · " + stringResource(Res.string.class_results, results),
                style = KnackTheme.type.smallBold,
                color = bench.help,
                modifier = Modifier.testTag("class-now"),
            )
        }
        if (kits.isNotEmpty() && selected != null) {
            // Many kits do not fit in one row: the row scrolls so the start buttons stay on screen.
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                BenchSegmented(
                    kits.map { it.procedureId to it.title },
                    selected,
                    onSelect,
                    Modifier.testTag("class-kits"),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BenchOutlinedButton(
                stringResource(Res.string.class_start_practice),
                { onStart(Mode.Practice) },
                enabled = selected != null,
                modifier = Modifier.testTag("class-start-practice"),
            )
            BrassButton(
                stringResource(Res.string.class_start_exam),
                { onStart(Mode.Exam) },
                enabled = selected != null,
                modifier = Modifier.testTag("class-start-exam"),
            )
            BenchOutlinedButton(
                stringResource(Res.string.class_end),
                onEnd,
                enabled = results > 0,
                modifier = Modifier.testTag("class-end"),
            )
        }
    }
}
