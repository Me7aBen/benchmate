package io.github.me7aben.knack.ui.system

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.grade_scale_letter
import io.github.me7aben.knack.resources.grade_scale_percent
import io.github.me7aben.knack.resources.grade_scale_twenty
import io.github.me7aben.knack.resources.settings_character
import io.github.me7aben.knack.resources.settings_grade_scale
import io.github.me7aben.knack.resources.settings_import
import io.github.me7aben.knack.resources.settings_import_hint
import io.github.me7aben.knack.resources.settings_language
import io.github.me7aben.knack.resources.settings_offline
import io.github.me7aben.knack.resources.settings_reminder
import io.github.me7aben.knack.resources.settings_sound
import io.github.me7aben.knack.resources.settings_title
import io.github.me7aben.knack.resources.settings_vibration
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.BenchSwitch
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

private const val DIVIDER_ALPHA = 0.1f

/**
 * Settings: language, sound, vibration, a daily reminder, importing a kit and showing the buddy.
 * Stateless: every change goes out as a new [AppSettings] through [onChange].
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onTeacherKits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Bench.Gutter,
                    end = Bench.Gutter,
                    top = Bench.Gutter,
                    bottom =
                        Bench.BuddySize + Bench.Gutter,
                ).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(Bench.CardGap),
        ) {
            Text(
                stringResource(Res.string.settings_title),
                style = KnackTheme.type.bar,
                color = bench.title,
                modifier = Modifier.heightIn(min = Bench.BarHeight).wrapContentHeight(),
            )
            DevicePanel(settings, onChange)
            KitsPanel(settings, onChange, onTeacherKits)
            BenchPanel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.settings_offline), style = KnackTheme.type.help, color = bench.help)
            }
        }
        if (settings.showCharacter) {
            BenchBuddy(
                BuddyState(),
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom)
                    .size(Bench.BuddySize),
                belly = null,
            )
        }
    }
}

/** Language, sound, vibration and the reminder. */
@Composable
private fun DevicePanel(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    BenchPanel(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(stringResource(Res.string.settings_language), divider = false) {
                BenchSegmented(
                    listOf("en" to "EN", "es" to "ES"),
                    settings.language,
                    { onChange(settings.copy(language = it)) },
                    Modifier.testTag("settings-language"),
                )
            }
            SwitchRow(stringResource(Res.string.settings_sound), settings.sound, "settings-sound") {
                onChange(settings.copy(sound = it))
            }
            SwitchRow(stringResource(Res.string.settings_vibration), settings.vibration, "settings-vibration") {
                onChange(settings.copy(vibration = it))
            }
            SwitchRow(
                stringResource(Res.string.settings_reminder),
                settings.reminder,
                "settings-reminder",
                caption = settings.reminderTime,
            ) { onChange(settings.copy(reminder = it)) }
        }
    }
}

/** Where the teacher's kits come from, showing the buddy and the grade scale of results. */
@Composable
private fun KitsPanel(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onTeacherKits: () -> Unit,
) {
    val bench = KnackTheme.bench
    BenchPanel(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(
                stringResource(Res.string.settings_import),
                divider = false,
                caption = stringResource(Res.string.settings_import_hint),
                modifier =
                    Modifier
                        .clickable(
                            role = Role.Button,
                            onClick = onTeacherKits,
                        ).testTag("settings-teacher-kits"),
            ) { Text("+", style = KnackTheme.type.bar, color = bench.title) }
            SwitchRow(
                stringResource(Res.string.settings_character),
                settings.showCharacter,
                "settings-character",
            ) { onChange(settings.copy(showCharacter = it)) }
            SettingRow(stringResource(Res.string.settings_grade_scale)) {
                BenchSegmented(
                    listOf(
                        GradeScale.Percent to stringResource(Res.string.grade_scale_percent),
                        GradeScale.Twenty to stringResource(Res.string.grade_scale_twenty),
                        GradeScale.Letter to stringResource(Res.string.grade_scale_letter),
                    ),
                    settings.gradeScale,
                    { onChange(settings.copy(gradeScale = it)) },
                    Modifier.testTag("settings-grade-scale"),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    caption: String? = null,
    onChange: (Boolean) -> Unit,
) {
    SettingRow(label, caption = caption) { BenchSwitch(checked, onChange, Modifier.testTag(tag)) }
}

@Composable
private fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    divider: Boolean = true,
    control: @Composable () -> Unit,
) {
    val bench = KnackTheme.bench
    if (divider) HorizontalDivider(color = bench.title.copy(alpha = DIVIDER_ALPHA))
    Row(
        modifier.fillMaxWidth().heightIn(min = Bench.ListRowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = KnackTheme.type.body, color = bench.title)
            caption?.let { Text(it, style = KnackTheme.type.small, color = bench.help) }
        }
        control()
    }
}
