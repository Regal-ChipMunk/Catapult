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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.ui.QuizSessionState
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
fun QuestionScreen(
    session: QuizSessionState,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onCloseQuiz: () -> Unit,
    onNavigateToResult: () -> Unit,
    onNavigateToAuthor: () -> Unit
) {
    BackHandler { onCloseQuiz() }

    LaunchedEffect(session.activeResult) {
        if (session.activeResult != null) {
            onNavigateToResult()
        }
    }

    val extra = CatapultTheme.extraColors
    val total = session.pool.size
    val currentQuestion = session.pool.getOrNull(session.currentIdx)

    AdaptiveCenteredColumn {
        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close quiz session",
                    onClick = onCloseQuiz,
                    testTag = "question_close_btn"
                )
            },
            centerContent = {
                val fraction = if (total > 0) ((session.currentIdx + 1).toFloat() / total).coerceIn(0f, 1f) else 0f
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
                val counterText = if (total > 0) {
                    "${(session.currentIdx + 1).toString().padStart(2, '0')} / ${total.toString().padStart(2, '0')}"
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (currentQuestion == null) {
                // Empty state
                CatapultElevatedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatapultStatusPill(text = "No Questions")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CatapultNumericBadge(text = "Empty Bank")
                            CatapultNumericBadge(text = "Add Q&A")
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = stringResource(R.string.question_empty_stem),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.question_create_first),
                        style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(onClick = onNavigateToAuthor)
                            .padding(vertical = 4.dp)
                            .testTag("question_empty_create_link")
                    )
                }
            } else {
                // Clinical Vignette Card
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
                            CatapultStatusPill(text = currentQuestion.topic)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MetadataChip(currentQuestion.difficulty)
                                MetadataChip(currentQuestion.qtype)
                            }
                        }

                        val isUrgent = session.remainingSeconds <= 5
                        val mins = session.remainingSeconds / 60
                        val secs = session.remainingSeconds % 60
                        val formattedTimer = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isUrgent) MaterialTheme.colorScheme.errorContainer else extra.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Timer",
                                    tint = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = formattedTimer,
                                    style = MonoSmallStyle,
                                    color = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    val stemAnnotated = remember(currentQuestion.stem) {
                        RichTextUtils.htmlToAnnotatedString(currentQuestion.stem)
                    }
                    Text(
                        text = stemAnnotated,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (currentQuestion.questionImagePath.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        CatapultImagePreview(
                            imagePath = currentQuestion.questionImagePath,
                            contentDescription = "Clinical vignette attachment"
                        )
                    }

                    if (currentQuestion.prompt.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = currentQuestion.prompt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4 Answer Options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    currentQuestion.options().forEachIndexed { idx, optText ->
                        val isSelected = session.selectedIdx == idx
                        val letter = CatapultConstants.OPTION_LETTERS[idx]

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectOption(idx) }
                                .testTag("question_option_$letter"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else extra.surfaceContainerLowest,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = 1.dp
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
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else extra.surfaceContainerLow
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letter,
                                            style = MonoSmallStyle,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = optText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        CatapultBottomBar {
            CatapultPrimaryButton(
                text = stringResource(R.string.question_check_answer),
                enabled = currentQuestion != null && session.selectedIdx != null,
                onClick = onSubmitAnswer,
                testTag = "question_check_answer_btn"
            )
        }
    }
}

@Composable
private fun MetadataChip(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = CatapultTheme.extraColors.surfaceContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
