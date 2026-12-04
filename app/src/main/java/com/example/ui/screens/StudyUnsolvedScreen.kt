package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.data.QuestionEntity
import com.example.ui.RichTextUtils
import com.example.ui.StudyFilterState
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

@Composable
fun StudyUnsolvedScreen(
    allQuestions: List<QuestionEntity>,
    filterState: StudyFilterState,
    onSubjectChanged: (String) -> Unit,
    onDifficultyChanged: (String) -> Unit,
    onQtypeChanged: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val unsolvedAll = remember(allQuestions) {
        allQuestions.filter { it.lastStatus != "correct" && it.lastStatus != "incorrect" }
    }
    val selectedSubject = filterState.selectedSubject
    val selectedDifficulty = filterState.selectedDifficulty
    val selectedQtype = filterState.selectedQtype

    val filtered = remember(unsolvedAll, selectedSubject, selectedDifficulty, selectedQtype) {
        unsolvedAll.filter { q ->
            val subjOk = selectedSubject == "all" || q.topic == selectedSubject
            val diffOk = selectedDifficulty == "all" || q.difficulty == selectedDifficulty
            val qtypeOk = selectedQtype == "all" || q.qtype == selectedQtype
            subjOk && diffOk && qtypeOk
        }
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

    AdaptiveCenteredColumn {
        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to home",
                    onClick = onNavigateBack,
                    testTag = "study_back_btn"
                )
            },
            centerContent = {
                Text(
                    text = stringResource(R.string.study_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            trailingContent = {
                CatapultNumericBadge(text = "${unsolvedAll.size} Unsolved")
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.study_headline),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.study_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CatapultDropdownField(
                        selectedLabel = if (selectedSubject == "all") "All 19 Subjects" else selectedSubject,
                        options = subjectOptions,
                        onSelected = onSubjectChanged,
                        compact = true,
                        testTag = "study_subject_dropdown"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatapultDropdownField(
                            selectedLabel = if (selectedDifficulty == "all") "All Difficulties" else selectedDifficulty,
                            options = difficultyOptions,
                            onSelected = onDifficultyChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "study_difficulty_dropdown"
                        )
                        CatapultDropdownField(
                            selectedLabel = if (selectedQtype == "all") "All Types" else selectedQtype,
                            options = qtypeOptions,
                            onSelected = onQtypeChanged,
                            modifier = Modifier.weight(1f),
                            compact = true,
                            testTag = "study_qtype_dropdown"
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    val emptyMsg = if (unsolvedAll.isEmpty()) {
                        stringResource(R.string.study_empty)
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
                items(filtered, key = { it.id }) { q ->
                    StudyQuestionCard(q = q)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyQuestionCard(q: QuestionEntity) {
    val extra = CatapultTheme.extraColors
    val numLabel = q.questionNumber.toString().padStart(2, '0')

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
                }
            }

            CatapultStatusPill(text = "Unsolved")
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
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = extra.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Answer Explanation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val rationaleAnnotated = remember(q.rationaleBody) {
                    RichTextUtils.htmlToAnnotatedString(q.rationaleBody)
                }
                Text(
                    text = rationaleAnnotated,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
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
