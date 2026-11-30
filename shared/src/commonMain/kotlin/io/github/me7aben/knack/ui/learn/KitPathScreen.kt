package io.github.me7aben.knack.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.back_label
import io.github.me7aben.knack.resources.path_capsule
import io.github.me7aben.knack.resources.path_exam
import io.github.me7aben.knack.resources.path_guided
import io.github.me7aben.knack.resources.path_review_due
import io.github.me7aben.knack.resources.path_skills
import io.github.me7aben.knack.resources.path_solo
import io.github.me7aben.knack.resources.path_watch
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.SectionLabel
import io.github.me7aben.knack.ui.theme.drawBackArrow
import io.github.me7aben.knack.ui.theme.drawCheck
import io.github.me7aben.knack.ui.theme.drawLock
import io.github.me7aben.knack.ui.theme.drawPlay
import org.jetbrains.compose.resources.stringResource

private const val LOCKED_ALPHA = 0.6f
private val LearnBuddy = 124.dp

// The learning flow (capsule → watch → guided → solo → exam, skills, recall) is drawn here from
// UI-only data. The engine does not model stages, skills or recall questions yet; these screens
// take plain values so they can be wired to it once it does, without changing their look.

/**
 * A kit's path: the stages with what is done, current and still locked, and the skills done without
 * help. Tapping an open stage calls [onStage].
 */
@Composable
fun KitPathScreen(
    kitTitle: String,
    stages: List<LearnStage>,
    skills: List<SkillMeter>,
    onBack: () -> Unit,
    onStage: (StageKind) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.height(Bench.BarHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoundBenchButton(onBack, stringResource(Res.string.back_label)) { drawBackArrow(it) }
                Text(kitTitle, style = KnackTheme.type.bodyBold, color = bench.title)
            }
            BenchPanel(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stages.forEach { StageRow(it) { onStage(it.kind) } }
                }
            }
            BenchPanel(Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel(stringResource(Res.string.path_skills), Modifier.padding(bottom = 2.dp))
                    skills.forEach { SkillRow(it) }
                }
            }
        }
        BenchBuddy(
            BuddyState(),
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom)
                .size(LearnBuddy),
            belly = null,
        )
    }
}

@Composable
private fun StageRow(
    stage: LearnStage,
    onClick: () -> Unit,
) {
    val bench = KnackTheme.bench
    val shape = RoundedCornerShape(14.dp)
    val current = stage.status == StageStatus.Current
    val locked = stage.status == StageStatus.Locked
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Bench.RowHeight)
            .graphicsLayer { alpha = if (locked) LOCKED_ALPHA else 1f }
            .clip(shape)
            .then(
                if (current) {
                    Modifier
                        .background(bench.brassButton.copy(alpha = 0.14f))
                        .border(2.dp, bench.brassButton, shape)
                } else {
                    Modifier
                },
            ).clickable(enabled = !locked, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("stage-${stage.kind}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (fill, ink) =
            when (stage.status) {
                StageStatus.Done -> KnackTheme.feedback.correct to bench.paper
                StageStatus.Current -> bench.brassButton to bench.onBrass
                StageStatus.Locked -> bench.title.copy(alpha = 0.12f) to bench.title
            }
        Box(
            Modifier
                .size(40.dp)
                .background(fill, CircleShape)
                .border(3.dp, if (locked) bench.title.copy(alpha = 0.4f) else bench.ink, CircleShape)
                .padding(11.dp),
        ) {
            Canvas(Modifier.matchParentSize()) {
                when (stage.status) {
                    StageStatus.Done -> drawCheck(ink)
                    StageStatus.Current -> drawPlay(ink)
                    StageStatus.Locked -> drawLock(ink)
                }
            }
        }
        Column {
            Text(
                stringResource(stage.kind.label()),
                style = KnackTheme.type.bodyBold,
                color = bench.title,
            )
            Text(stage.subtitle, style = KnackTheme.type.small, color = bench.help)
        }
    }
}

private fun StageKind.label() =
    when (this) {
        StageKind.Capsule -> Res.string.path_capsule
        StageKind.Watch -> Res.string.path_watch
        StageKind.Guided -> Res.string.path_guided
        StageKind.Solo -> Res.string.path_solo
        StageKind.Exam -> Res.string.path_exam
    }

@Composable
private fun SkillRow(skill: SkillMeter) {
    val bench = KnackTheme.bench
    Row(
        Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            skill.name,
            style = KnackTheme.type.help,
            color = bench.title,
            modifier = Modifier.weight(1f),
        )
        if (skill.reviewDue) {
            Text(
                stringResource(Res.string.path_review_due),
                style = KnackTheme.type.smallBold,
                color = KnackTheme.feedback.mistake,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(SkillMeter.MAX) { i ->
                Box(
                    Modifier
                        .size(width = 16.dp, height = 10.dp)
                        .background(
                            if (i <
                                skill.level
                            ) {
                                bench.brassButton
                            } else {
                                bench.title.copy(alpha = 0.15f)
                            },
                            CircleShape,
                        ),
                )
            }
        }
    }
}
