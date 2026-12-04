package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.ui.QuizConfigState
import com.example.ui.components.AdaptiveCenteredColumn
import com.example.ui.components.CatapultBottomBar
import com.example.ui.components.CatapultCircleIconButton
import com.example.ui.components.CatapultElevatedCard
import com.example.ui.components.CatapultNumericBadge
import com.example.ui.components.CatapultPrimaryButton
import com.example.ui.components.CatapultTopBar
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartQuizScreen(
    config: QuizConfigState,
    totalBankCount: Int,
    unansweredCount: Int,
    onToggleSubject: (String) -> Unit,
    onToggleAllSubjects: () -> Unit,
    onToggleDifficulty: (String) -> Unit,
    onToggleAllDifficulties: () -> Unit,
    onToggleQtype: (String) -> Unit,
    onToggleAllQtypes: () -> Unit,
    onChangeCount: (Int) -> Unit,
    onToggleRepeatAnswered: (Boolean) -> Unit,
    onStartQuiz: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val eligibleCount = if (config.repeatAnsweredQuestions) totalBankCount else unansweredCount
    val hasQuestions = eligibleCount > 0

    AdaptiveCenteredColumn {
        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to home",
                    onClick = onNavigateBack,
                    testTag = "start_quiz_back_btn"
                )
            },
            centerContent = {
                Text(
                    text = stringResource(R.string.start_quiz_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            trailingContent = {
                val badge = if (hasQuestions) "${config.questionCount} Qs" else "0 Qs"
                CatapultNumericBadge(text = badge)
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Editorial Intro
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.start_quiz_headline),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.start_quiz_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Subjects (Multi-select)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.start_quiz_subjects),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val allSelected = config.selectedSubjects.size == CatapultConstants.ALL_SUBJECTS.size
                    Text(
                        text = if (allSelected) stringResource(R.string.start_quiz_clear_all) else stringResource(R.string.start_quiz_select_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleAllSubjects)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("start_quiz_toggle_all_subjects")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CatapultConstants.ALL_SUBJECTS.forEach { subject ->
                        val active = config.selectedSubjects.contains(subject)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onToggleSubject(subject) }
                                .testTag("subject_chip_$subject"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else CatapultTheme.extraColors.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 2. Difficulty (Multi-select)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.start_quiz_difficulty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val allDiffsSelected = config.selectedDifficulties.size == CatapultConstants.DIFFICULTIES.size
                    Text(
                        text = if (allDiffsSelected) stringResource(R.string.start_quiz_clear_all) else stringResource(R.string.start_quiz_select_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleAllDifficulties)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("start_quiz_toggle_all_difficulties")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CatapultConstants.DIFFICULTIES.forEach { diff ->
                        val active = config.selectedDifficulties.contains(diff)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onToggleDifficulty(diff) }
                                .testTag("difficulty_btn_$diff"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (active) MaterialTheme.colorScheme.surfaceVariant else CatapultTheme.extraColors.surfaceContainerLowest,
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = diff,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 3. Question Type (Multi-select: Clinical / Theoretical / Mixed)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.start_quiz_type),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val allQtypesSelected = config.selectedQtypes.size == CatapultConstants.QUESTION_TYPES.size
                    Text(
                        text = if (allQtypesSelected) stringResource(R.string.start_quiz_clear_all) else stringResource(R.string.start_quiz_select_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleAllQtypes)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("start_quiz_toggle_all_qtypes")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QTypeOption(
                        label = "Clinical",
                        icon = Icons.Default.MedicalServices,
                        active = config.selectedQtypes.contains("Clinical"),
                        onClick = { onToggleQtype("Clinical") },
                        modifier = Modifier.weight(1f)
                    )
                    QTypeOption(
                        label = "Theoretical",
                        icon = Icons.Default.Biotech,
                        active = config.selectedQtypes.contains("Theoretical"),
                        onClick = { onToggleQtype("Theoretical") },
                        modifier = Modifier.weight(1f)
                    )
                    QTypeOption(
                        label = "Mixed",
                        icon = Icons.Default.Shuffle,
                        active = config.selectedQtypes.contains("Mixed"),
                        onClick = { onToggleQtype("Mixed") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Number of Questions (1 to 100)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.start_quiz_count),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.start_quiz_count_range),
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                CatapultElevatedCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = config.questionCount.toString(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = " ${stringResource(R.string.start_quiz_questions_label)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Slider(
                        value = config.questionCount.toFloat(),
                        onValueChange = { onChangeCount(it.roundToInt().coerceIn(1, 100)) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = CatapultTheme.extraColors.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("question_count_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("50", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("100", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 5. Repeat Answered Questions Toggle
            CatapultElevatedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.start_quiz_repeat_answered),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.start_quiz_repeat_answered_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = config.repeatAnsweredQuestions,
                        onCheckedChange = onToggleRepeatAnswered,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                            uncheckedTrackColor = CatapultTheme.extraColors.surfaceContainerHigh
                        ),
                        modifier = Modifier.testTag("repeat_answered_switch")
                    )
                }
            }
        }

        // Bottom Start Action Bar
        CatapultBottomBar {
            val subjCount = config.selectedSubjects.size
            val subjLabel = if (subjCount == 1) "1 subject" else "$subjCount subjects"
            val diffLabel = when (config.selectedDifficulties.size) {
                1 -> config.selectedDifficulties.first()
                CatapultConstants.DIFFICULTIES.size -> "All difficulties"
                else -> "${config.selectedDifficulties.size} difficulties"
            }
            val typeLabel = when (config.selectedQtypes.size) {
                1 -> config.selectedQtypes.first()
                CatapultConstants.QUESTION_TYPES.size -> "All types"
                else -> "${config.selectedQtypes.size} types"
            }
            val summaryText = when {
                totalBankCount == 0 -> stringResource(R.string.start_quiz_empty_summary)
                !hasQuestions -> stringResource(R.string.start_quiz_no_unanswered_summary)
                else -> "$subjLabel · $diffLabel · $typeLabel · ${config.questionCount} Qs"
            }
            Text(
                text = summaryText,
                style = MonoSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            CatapultPrimaryButton(
                text = stringResource(R.string.start_quiz_title),
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                enabled = hasQuestions,
                onClick = onStartQuiz,
                testTag = "start_quiz_submit_btn"
            )
        }
    }
}

@Composable
private fun QTypeOption(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("qtype_btn_$label"),
        shape = MaterialTheme.shapes.medium,
        color = if (active) MaterialTheme.colorScheme.surfaceVariant else CatapultTheme.extraColors.surfaceContainerLowest,
        border = BorderStroke(
            if (active) 2.dp else 1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
