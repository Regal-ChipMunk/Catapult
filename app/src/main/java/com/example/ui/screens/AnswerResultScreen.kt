package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.ui.ActiveQuizResult
import com.example.ui.RichTextUtils
import com.example.ui.components.AdaptiveCenteredColumn
import com.example.ui.components.CatapultBottomBar
import com.example.ui.components.CatapultCircleIconButton
import com.example.ui.components.CatapultElevatedCard
import com.example.ui.components.CatapultImagePreview
import com.example.ui.components.CatapultNumericBadge
import com.example.ui.components.CatapultPrimaryButton
import com.example.ui.components.CatapultStatusPill
import com.example.ui.components.CatapultTopBar
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnswerResultScreen(
    activeResult: ActiveQuizResult?,
    onNextOrFinish: () -> Unit,
    onCloseQuiz: () -> Unit,
    onNavigateToAuthor: () -> Unit
) {
    BackHandler { onCloseQuiz() }

    val extra = CatapultTheme.extraColors

    AdaptiveCenteredColumn {
        val currentIdx = activeResult?.currentIdx ?: 0
        val totalQuestions = activeResult?.totalQuestions ?: 0
        val fraction = if (totalQuestions > 0) ((currentIdx + 1).toFloat() / totalQuestions).coerceIn(0f, 1f) else 0f

        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close quiz session",
                    onClick = onCloseQuiz,
                    testTag = "result_close_btn"
                )
            },
            centerContent = {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(extra.surfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            },
            trailingContent = {
                val counterText = if (totalQuestions > 0) {
                    "${(currentIdx + 1).toString().padStart(2, '0')} / ${totalQuestions.toString().padStart(2, '0')}"
                } else {
                    "00 / 00"
                }
                CatapultNumericBadge(text = counterText)
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeResult == null) {
                CatapultElevatedCard {
                    CatapultStatusPill(text = "No Result")
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CatapultNumericBadge(text = "Empty Bank")
                        CatapultNumericBadge(text = "Add Q&A")
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = "No active question result. Start a quiz or add your own NEET-PG questions first.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Create a question",
                        style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(onClick = onNavigateToAuthor)
                            .padding(vertical = 4.dp)
                    )
                }
            } else {
                val q = activeResult.question
                val correctIdx = q.correctIndex.coerceIn(0, 3)
                val selectedIdx = activeResult.selectedIdx
                val isCorrect = selectedIdx != null && selectedIdx == correctIdx
                val qNumPrefix = "#${q.questionNumber.toString().padStart(2, '0')} · "

                // Vignette Card
                CatapultElevatedCard {
                    CatapultStatusPill(text = "$qNumPrefix${q.topic}")
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatapultNumericBadge(text = q.difficulty)
                        CatapultNumericBadge(text = q.qtype)
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    val stemAnnotated = remember(q.stem) { RichTextUtils.htmlToAnnotatedString(q.stem) }
                    Text(
                        text = stemAnnotated,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (q.questionImagePath.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        CatapultImagePreview(
                            imagePath = q.questionImagePath,
                            contentDescription = "Clinical vignette attachment"
                        )
                    }

                    if (q.prompt.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = q.prompt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4 Post-Answer Option Cards
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options().forEachIndexed { idx, optText ->
                        val letter = CatapultConstants.OPTION_LETTERS[idx]
                        val isOptionCorrect = idx == correctIdx
                        val isSelectedWrong = idx == selectedIdx && !isCorrect

                        val bg = when {
                            isOptionCorrect -> extra.highlightCorrectBg
                            isSelectedWrong -> MaterialTheme.colorScheme.errorContainer
                            else -> extra.surfaceContainerLow
                        }
                        val border = when {
                            isOptionCorrect -> extra.highlightCorrectBorder
                            isSelectedWrong -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val borderW = if (isOptionCorrect || isSelectedWrong) 2.dp else 1.dp
                        val badgeBg = when {
                            isOptionCorrect -> extra.success
                            isSelectedWrong -> MaterialTheme.colorScheme.error
                            else -> extra.surfaceContainerHigh
                        }
                        val badgeText = when {
                            isOptionCorrect -> extra.onSuccess
                            isSelectedWrong -> MaterialTheme.colorScheme.onError
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val optTextColor = when {
                            isOptionCorrect -> extra.highlightCorrectText
                            isSelectedWrong -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = bg,
                            border = BorderStroke(borderW, border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letter,
                                            style = MonoSmallStyle,
                                            color = badgeText
                                        )
                                    }
                                }
                                Text(
                                    text = optText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = optTextColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 4.dp)
                                )
                                if (isOptionCorrect) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Correct option",
                                        tint = if (extra.highlightCorrectBorder == extra.success) extra.success else extra.highlightCorrectBorder,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(20.dp)
                                    )
                                } else if (isSelectedWrong) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = "Selected wrong option",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Post-Answer Rationale Card
                CatapultElevatedCard(
                    borderColor = if (isCorrect) extra.highlightCorrectBorder else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCorrect) {
                            CatapultStatusPill(
                                text = stringResource(R.string.result_correct),
                                icon = Icons.Default.CheckCircle,
                                containerColor = extra.successContainer,
                                contentColor = extra.onSuccessContainer
                            )
                        } else {
                            CatapultStatusPill(
                                text = if (selectedIdx == null) stringResource(R.string.result_time_up) else stringResource(R.string.result_incorrect),
                                icon = Icons.Default.Cancel,
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Answer: ${CatapultConstants.OPTION_LETTERS[correctIdx]}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    val rationaleAnnotated = remember(q.rationaleBody) {
                        RichTextUtils.htmlToAnnotatedString(q.rationaleBody)
                    }
                    Text(
                        text = rationaleAnnotated,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (q.explanationImagePath.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        CatapultImagePreview(
                            imagePath = q.explanationImagePath,
                            contentDescription = "Explanation attachment"
                        )
                    }
                }
            }
        }

        CatapultBottomBar {
            val buttonLabel = when {
                activeResult == null -> stringResource(R.string.result_back_home)
                activeResult.currentIdx + 1 < activeResult.totalQuestions -> stringResource(R.string.result_next_question)
                else -> stringResource(R.string.result_finish_quiz)
            }
            CatapultPrimaryButton(
                text = buttonLabel,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = {
                    if (activeResult == null) onCloseQuiz() else onNextOrFinish()
                },
                testTag = "result_next_btn"
            )
        }
    }
}
