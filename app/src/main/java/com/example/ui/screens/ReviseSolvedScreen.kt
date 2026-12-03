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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.data.QuestionEntity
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
    onNavigateBack: () -> Unit
) {
    val solvedAll = remember(allQuestions) {
        allQuestions.filter { it.lastStatus == "correct" || it.lastStatus == "incorrect" }
    }
    val correctCount = remember(solvedAll) { solvedAll.count { it.lastStatus == "correct" } }
    val incorrectCount = solvedAll.size - correctCount

    var statusFilter by remember { mutableStateOf(ReviseStatusFilter.ALL) }
    var selectedSubject by remember { mutableStateOf("all") }
    var sortOrder by remember { mutableStateOf(ReviseSortOrder.LAST_ATTEMPTED) }

    val filteredAndSorted = remember(solvedAll, statusFilter, selectedSubject, sortOrder) {
        solvedAll
            .filter { q ->
                val statusOk = when (statusFilter) {
                    ReviseStatusFilter.ALL -> true
                    ReviseStatusFilter.CORRECT -> q.lastStatus == "correct"
                    ReviseStatusFilter.INCORRECT -> q.lastStatus == "incorrect"
                }
                val subjOk = selectedSubject == "all" || q.topic == selectedSubject
                statusOk && subjOk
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.revise_headline),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReviseFilterChip(
                            label = "All (${solvedAll.size})",
                            active = statusFilter == ReviseStatusFilter.ALL,
                            onClick = { statusFilter = ReviseStatusFilter.ALL },
                            testTag = "revise_filter_all"
                        )
                        ReviseFilterChip(
                            label = "Correct ($correctCount)",
                            active = statusFilter == ReviseStatusFilter.CORRECT,
                            onClick = { statusFilter = ReviseStatusFilter.CORRECT },
                            testTag = "revise_filter_correct"
                        )
                        ReviseFilterChip(
                            label = "Missed ($incorrectCount)",
                            active = statusFilter == ReviseStatusFilter.INCORRECT,
                            onClick = { statusFilter = ReviseStatusFilter.INCORRECT },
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
                            onSelected = { selectedSubject = it },
                            modifier = Modifier.weight(1f),
                            testTag = "revise_subject_dropdown"
                        )
                        CatapultDropdownField(
                            selectedLabel = if (sortOrder == ReviseSortOrder.LAST_ATTEMPTED) "Sort: Last Attempted" else "Sort: Question #",
                            options = sortOptions,
                            onSelected = { sortOrder = it },
                            modifier = Modifier.weight(1f),
                            testTag = "revise_sort_dropdown"
                        )
                    }
                }
            }

            if (filteredAndSorted.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.revise_empty),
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
            .heightIn(min = 36.dp)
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviseQuestionCard(q: QuestionEntity) {
    val extra = CatapultTheme.extraColors
    val isCorrect = q.lastStatus == "correct"
    val numLabel = q.questionNumber.toString().padStart(2, '0')
    val correctLetter = CatapultConstants.OPTION_LETTERS[q.correctIndex.coerceIn(0, 3)]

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
                    contentColor = extra.onSuccessContainer
                )
            } else {
                CatapultStatusPill(
                    text = "Incorrect",
                    icon = Icons.Default.Cancel,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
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

        val expBg = if (isCorrect) extra.successContainer else extra.surfaceContainerLow
        val expTitleColor = if (isCorrect) extra.onSuccessContainer else MaterialTheme.colorScheme.secondary
        val expBodyColor = if (isCorrect) extra.onSuccessContainer else MaterialTheme.colorScheme.onSurface

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = expBg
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
