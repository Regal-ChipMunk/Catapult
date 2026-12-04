package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.data.QuestionEntity
import com.example.ui.ReviseFilterState
import com.example.ui.ReviseSortOrder
import com.example.ui.ReviseStatusFilter
import com.example.ui.RichTextUtils
import com.example.ui.components.AdaptiveCenteredColumn
import com.example.ui.components.CatapultCircleIconButton
import com.example.ui.components.CatapultDropdownField
import com.example.ui.components.CatapultElevatedCard
import com.example.ui.components.CatapultImagePreview
import com.example.ui.components.CatapultNumericBadge
import com.example.ui.components.CatapultStatusPill
import com.example.ui.components.CatapultTopBar
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviseSolvedScreen(
    allQuestions: List<QuestionEntity>,
    filterState: ReviseFilterState,
    onStatusFilterChanged: (ReviseStatusFilter) -> Unit,
    onSubjectChanged: (String) -> Unit,
    onDifficultyChanged: (String) -> Unit,
    onQtypeChanged: (String) -> Unit,
    onSortOrderChanged: (ReviseSortOrder) -> Unit,
    onNavigateBack: () -> Unit
) {
    val solvedAll = remember(allQuestions) {
        allQuestions.filter { it.lastStatus == "correct" || it.lastStatus == "incorrect" }
    }
    val correctCount = remember(solvedAll) { solvedAll.count { it.lastStatus == "correct" } }
    val incorrectCount = solvedAll.size - correctCount

    val statusFilter = filterState.statusFilter
    val selectedSubject = filterState.selectedSubject
    val selectedDifficulty = filterState.selectedDifficulty
    val selectedQtype = filterState.selectedQtype
    val sortOrder = filterState.sortOrder

    val filteredAndSorted = remember(
        solvedAll,
        statusFilter,
        selectedSubject,
        selectedDifficulty,
        selectedQtype,
        sortOrder
    ) {
        solvedAll
            .filter { q ->
                val statusOk = when (statusFilter) {
                    ReviseStatusFilter.ALL -> true
                    ReviseStatusFilter.CORRECT -> q.lastStatus == "correct"
                    ReviseStatusFilter.INCORRECT -> q.lastStatus == "incorrect"
                }
                val subjOk = selectedSubject == "all" || q.topic == selectedSubject
                val diffOk = selectedDifficulty == "all" || q.difficulty == selectedDifficulty
                val qtypeOk = selectedQtype == "all" || q.qtype == selectedQtype
                statusOk && subjOk && diffOk && qtypeOk
            }
            .sortedWith(
                when (sortOrder) {
                    ReviseSortOrder.LAST_ATTEMPTED -> compareByDescending<QuestionEntity> { it.lastAttemptedAt ?: 0L }
                    ReviseSortOrder.QUESTION_NUMBER -> compareBy { it.questionNumber }
                }
            )
    }

    val subjectOptions = remember {
        listOf("all" to "All 19 Subjects") + CatapultConstants.ALL_SUBJECTS.map { it to it }
    }
    val difficultyOptions = remember {
        listOf("all" to "All Difficulties") + CatapultConstants.DIFFICULTIES.map { it to it }
    }
    val qtypeOptions = remember {
        listOf("all" to "All Types") + CatapultConstants.QUESTION_TYPES.map { it to it }
    }
    val sortOptions = remember {
        listOf(
            ReviseSortOrder.LAST_ATTEMPTED to "Sort: Last Attempted",
            ReviseSortOrder.QUESTION_NUMBER to "Sort: Question #"
        )
    }

    AdaptiveCenteredColumn {
        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to home",
                    onClick = onNavigateBack,
                    testTag = "revise_back_btn"
                )
            },
            centerContent = {
                Text(
                    text = stringResource(R.string.revise_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            trailingContent = {
                CatapultNumericBadge(text = "${solvedAll.size} Solved")
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.revise_headline),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReviseFilterChip(
                            label = "All (${solvedAll.size})",
                            active = statusFilter == ReviseStatusFilter.ALL,
                            onClick = { onStatusFilterChanged(ReviseStatusFilter.ALL) },
                            testTag = "revise_filter_all"
                        )
                        ReviseFilterChip(
                            label = "Correct ($correctCount)",
                            active = statusFilter == ReviseStatusFilter.CORRECT,
                            onClick = { onStatusFilterChanged(ReviseStatusFilter.CORRECT) },
                            testTag = "revise_filter_correct"
                        )
                        ReviseFilterChip(
                            label = "Missed ($incorrectCount)",
                            active = statusFilter == ReviseStatusFilter.INCORRECT,
                            onClick = { onStatusFilterChanged(ReviseStatusFilter.INCORRECT) },
                            testTag = "revise_filter_incorrect"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatapultDropdownField(
                            selectedLabel = if (selectedSubject == "all") "All 19 Subjects" else selectedSubject,
                            options = subjectOptions,
                            onSelected = onSubjectChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "revise_subject_dropdown"
                        )
                        CatapultDropdownField(
                            selectedLabel = if (selectedDifficulty == "all") "All Difficulties" else selectedDifficulty,
                            options = difficultyOptions,
                            onSelected = onDifficultyChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "revise_difficulty_dropdown"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatapultDropdownField(
                            selectedLabel = if (selectedQtype == "all") "All Types" else selectedQtype,
                            options = qtypeOptions,
                            onSelected = onQtypeChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "revise_qtype_dropdown"
                        )
                        CatapultDropdownField(
                            selectedLabel = if (sortOrder == ReviseSortOrder.LAST_ATTEMPTED) "Sort: Last Attempted" else "Sort: Question #",
                            options = sortOptions,
                            onSelected = onSortOrderChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "revise_sort_dropdown"
                        )
                    }
                }
            }

            if (filteredAndSorted.isEmpty()) {
                item {
                    val emptyMsg = if (solvedAll.isEmpty()) {
                        stringResource(R.string.revise_empty)
                    } else {
                        stringResource(R.string.filter_no_matches)
                    }
                    Text(
                        text = emptyMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
            } else {
                items(filteredAndSorted, key = { it.id }) { q ->
                    ReviseQuestionCard(q = q)
                }
            }
        }
    }
}

@Composable
private fun ReviseFilterChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = if (active) MaterialTheme.colorScheme.primary else CatapultTheme.extraColors.surfaceContainerLowest,
        border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviseQuestionCard(q: QuestionEntity) {
    val extra = CatapultTheme.extraColors
    val isCorrect = q.lastStatus == "correct"
    val numLabel = q.questionNumber.toString().padStart(2, '0')
    val correctIdx = q.correctIndex.coerceIn(0, 3)
    val correctLetter = CatapultConstants.OPTION_LETTERS[correctIdx]
    val correctOptionText = q.options()[correctIdx]

    CatapultElevatedCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$numLabel · ${q.topic}",
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CatapultNumericBadge(text = q.difficulty)
                    CatapultNumericBadge(text = q.qtype)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extra.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatRelativeAttemptTime(q.lastAttemptedAt),
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isCorrect) {
                CatapultStatusPill(
                    text = "Correct",
                    icon = Icons.Default.CheckCircle,
                    containerColor = extra.successContainer,
                    contentColor = extra.onSuccessContainer,
                    shape = RoundedCornerShape(4.dp),
                    compact = true
                )
            } else {
                CatapultStatusPill(
                    text = "Incorrect",
                    icon = Icons.Default.Cancel,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(4.dp),
                    compact = true
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        val stemAnnotated = remember(q.stem) { RichTextUtils.htmlToAnnotatedString(q.stem) }
        Text(
            text = stemAnnotated,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (q.questionImagePath.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            CatapultImagePreview(
                imagePath = q.questionImagePath,
                contentDescription = "Question attachment"
            )
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("revise_correct_option_${q.id}"),
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = correctLetter,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Text(
                    text = correctOptionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp)
                )
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Correct option",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        val expBorderColor = if (isCorrect) extra.highlightCorrectBorder else MaterialTheme.colorScheme.error
        val expTitleColor = expBorderColor
        val expBodyColor = MaterialTheme.colorScheme.onSurface

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("revise_explanation_box_${q.id}"),
            shape = RoundedCornerShape(8.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, expBorderColor)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Answer Explanation · Option $correctLetter",
                    style = MaterialTheme.typography.labelSmall,
                    color = expTitleColor
                )
                val rationaleAnnotated = remember(q.rationaleBody) {
                    RichTextUtils.htmlToAnnotatedString(q.rationaleBody)
                }
                Text(
                    text = rationaleAnnotated,
                    style = MaterialTheme.typography.bodyMedium,
                    color = expBodyColor
                )
                if (q.explanationImagePath.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    CatapultImagePreview(
                        imagePath = q.explanationImagePath,
                        contentDescription = "Explanation attachment"
                    )
                }
            }
        }
    }
}

private fun formatRelativeAttemptTime(timestamp: Long?): String {
    if (timestamp == null || timestamp <= 0L) return "Attempted recently"
    val mins = ((System.currentTimeMillis() - timestamp) / 60000L).coerceAtLeast(1L)
    return if (mins < 60L) {
        "Attempted ${mins}m ago"
    } else {
        "Attempted ${mins / 60L}h ago"
    }
}
