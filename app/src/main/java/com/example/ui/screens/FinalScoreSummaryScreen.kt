package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.QuizSessionState
import com.example.ui.components.AdaptiveCenteredColumn
import com.example.ui.components.CatapultBottomBar
import com.example.ui.components.CatapultCircleIconButton
import com.example.ui.components.CatapultElevatedCard
import com.example.ui.components.CatapultNumericBadge
import com.example.ui.components.CatapultPrimaryButton
import com.example.ui.components.CatapultStatusPill
import com.example.ui.components.CatapultTopBar
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.roundToInt

@Composable
fun FinalScoreSummaryScreen(
    session: QuizSessionState,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val extra = CatapultTheme.extraColors
    val total = session.pool.size.coerceAtLeast(session.results.size)
    val correct = session.results.count { it == "correct" }
    val incorrect = session.results.count { it == "incorrect" }
    val unattempted = (total - correct - incorrect).coerceAtLeast(0)
    val accuracy = if (total > 0) ((correct * 100f) / total).roundToInt() else 0
    val totalStr = total.toString().padStart(2, '0')

    AdaptiveCenteredColumn {
        CatapultTopBar(
            leadingContent = {
                CatapultCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close quiz summary",
                    onClick = onBackToHome,
                    testTag = "summary_close_btn"
                )
            },
            centerContent = {
                Text(
                    text = stringResource(R.string.summary_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            trailingContent = {
                CatapultNumericBadge(text = "$totalStr / $totalStr")
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Score Hero Card
            CatapultElevatedCard {
                CatapultStatusPill(
                    text = "$accuracy% Accuracy",
                    icon = Icons.Default.CheckCircle,
                    containerColor = extra.successContainer,
                    contentColor = extra.onSuccessContainer
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "$correct of $total Correct",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(extra.surfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((accuracy / 100f).coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(extra.success)
                    )
                }
            }

            // Answer Summary List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryBreakdownRow(
                    icon = Icons.Default.CheckCircle,
                    iconBg = extra.successContainer,
                    iconTint = extra.onSuccessContainer,
                    label = stringResource(R.string.summary_correct),
                    count = correct,
                    countColor = MaterialTheme.colorScheme.onSurface
                )
                SummaryBreakdownRow(
                    icon = Icons.Default.Cancel,
                    iconBg = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    label = stringResource(R.string.summary_incorrect),
                    count = incorrect,
                    countColor = MaterialTheme.colorScheme.onSurface
                )
                SummaryBreakdownRow(
                    icon = Icons.Outlined.RemoveCircleOutline,
                    iconBg = extra.surfaceContainer,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    label = stringResource(R.string.summary_unattempted),
                    count = unattempted,
                    countColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        CatapultBottomBar {
            CatapultPrimaryButton(
                text = stringResource(R.string.summary_back_home),
                trailingIcon = Icons.Default.Home,
                onClick = onBackToHome,
                testTag = "summary_home_btn"
            )
        }
    }
}

@Composable
private fun SummaryBreakdownRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    count: Int,
    countColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = CatapultTheme.extraColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = iconBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = count.toString(),
                style = MonoSmallStyle,
                color = countColor
            )
        }
    }
}
