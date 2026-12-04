package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatapultConstants
import com.example.ui.RichFormatCommand
import com.example.ui.RichTextUtils
import com.example.ui.components.AdaptiveCenteredColumn
import com.example.ui.components.CatapultBottomBar
import com.example.ui.components.CatapultCircleIconButton
import com.example.ui.components.CatapultDropdownField
import com.example.ui.components.CatapultImagePreview
import com.example.ui.components.CatapultNumericBadge
import com.example.ui.components.CatapultPrimaryButton
import com.example.ui.components.CatapultSecondaryButton
import com.example.ui.components.CatapultTopBar
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.launch

@Composable
fun CreateQuestionScreen(
    initialQuestionNumber: Int,
    initialSubject: String,
    initialDifficulty: String,
    initialQtype: String,
    onSubjectChanged: (String) -> Unit,
    onDifficultyChanged: (String) -> Unit,
    onQtypeChanged: (String) -> Unit,
    onCopyImageFromUri: suspend (Uri) -> String?,
    onDeleteLocalImage: (String) -> Unit,
    onSaveQuestion: suspend (
        topic: String,
        difficulty: String,
        qtype: String,
        stemHtml: String,
        questionImagePath: String,
        options: List<String>,
        correctIndex: Int,
        rationaleHtml: String,
        explanationImagePath: String
    ) -> Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    var questionNumber by remember(initialQuestionNumber) { mutableStateOf(initialQuestionNumber) }
    var selectedSubject by remember { mutableStateOf(initialSubject) }
    var selectedDifficulty by remember { mutableStateOf(initialDifficulty) }
    var selectedQtype by remember { mutableStateOf(initialQtype) }

    var stemValue by remember { mutableStateOf(TextFieldValue("")) }
    var questionImagePath by remember { mutableStateOf("") }
    var questionImageName by remember { mutableStateOf<String?>(null) }

    var correctIndex by remember { mutableStateOf<Int?>(null) }
    val optionTexts = remember { mutableStateListOf("", "", "", "") }

    var explanationValue by remember { mutableStateOf(TextFieldValue("")) }
    var explanationImagePath by remember { mutableStateOf("") }
    var explanationImageName by remember { mutableStateOf<String?>(null) }

    val questionImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = onCopyImageFromUri(uri)
                if (copied != null) {
                    if (questionImagePath.isNotBlank()) onDeleteLocalImage(questionImagePath)
                    questionImagePath = copied
                    val rawName = resolveDisplayFileName(context, uri) ?: "question_image"
                    val base = rawName.substringBeforeLast('.', rawName).ifBlank { "question_image" }
                    questionImageName = "$base.jpg"
                } else {
                    snackbarHostState.showSnackbar("Could not import image. Supported formats: .jpg, .png, .webp.")
                }
            }
        }
    }

    val explanationImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = onCopyImageFromUri(uri)
                if (copied != null) {
                    if (explanationImagePath.isNotBlank()) onDeleteLocalImage(explanationImagePath)
                    explanationImagePath = copied
                    val rawName = resolveDisplayFileName(context, uri) ?: "explanation_image"
                    val base = rawName.substringBeforeLast('.', rawName).ifBlank { "explanation_image" }
                    explanationImageName = "$base.jpg"
                } else {
                    snackbarHostState.showSnackbar("Could not import image. Supported formats: .jpg, .png, .webp.")
                }
            }
        }
    }

    fun resetForm(nextNum: Int) {
        questionNumber = nextNum
        stemValue = TextFieldValue("")
        questionImagePath = ""
        questionImageName = null
        correctIndex = null
        for (i in 0..3) optionTexts[i] = ""
        explanationValue = TextFieldValue("")
        explanationImagePath = ""
        explanationImageName = null
    }

    suspend fun persistCurrentIfValid(): Boolean {
        val stemHtml = RichTextUtils.editorTextToHtml(stemValue.text)
        if (stemHtml.isBlank()) return false
        val rationaleHtml = RichTextUtils.editorTextToHtml(explanationValue.text)
        val nextNum = onSaveQuestion(
            selectedSubject,
            selectedDifficulty,
            selectedQtype,
            stemHtml,
            questionImagePath,
            optionTexts.toList(),
            correctIndex ?: 0,
            rationaleHtml,
            explanationImagePath
        )
        resetForm(nextNum)
        return true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AdaptiveCenteredColumn {
            val formattedQNum = questionNumber.toString().padStart(2, '0')
            CatapultTopBar(
                leadingContent = {
                    CatapultCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to home",
                        onClick = onNavigateBack,
                        testTag = "author_back_btn"
                    )
                },
                centerContent = {
                    Text(
                        text = stringResource(R.string.author_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                trailingContent = {
                    CatapultNumericBadge(text = "Q #$formattedQNum")
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // 0. Subject, Difficulty & Question Type
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.author_subject),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.author_19_subjects),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CatapultDropdownField(
                        selectedLabel = selectedSubject,
                        options = CatapultConstants.ALL_SUBJECTS.map { it to it },
                        onSelected = {
                            selectedSubject = it
                            onSubjectChanged(it)
                        },
                        testTag = "author_subject_dropdown"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.author_difficulty),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CatapultDropdownField(
                                selectedLabel = selectedDifficulty,
                                options = CatapultConstants.DIFFICULTIES.map { it to it },
                                onSelected = {
                                    selectedDifficulty = it
                                    onDifficultyChanged(it)
                                },
                                testTag = "author_difficulty_dropdown"
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.author_qtype),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CatapultDropdownField(
                                selectedLabel = selectedQtype,
                                options = CatapultConstants.QUESTION_TYPES.map { it to it },
                                onSelected = {
                                    selectedQtype = it
                                    onQtypeChanged(it)
                                },
                                testTag = "author_qtype_dropdown"
                            )
                        }
                    }
                }

                // 1. Question Stem + Media
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.author_question),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.author_stem_media),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    RichEditorCard(
                        value = stemValue,
                        onValueChange = { stemValue = it },
                        placeholder = stringResource(R.string.author_stem_placeholder),
                        onFormat = { cmd -> stemValue = RichTextUtils.applyFormat(stemValue, cmd) },
                        testTag = "author_stem_input"
                    )

                    ImageUploadSlot(
                        label = questionImageName ?: stringResource(R.string.author_add_q_image),
                        imagePath = questionImagePath,
                        onPickImage = {
                            questionImagePicker.launch(
                                arrayOf("image/*", "image/webp", "image/jpeg", "image/png")
                            )
                        },
                        onRemoveImage = {
                            onDeleteLocalImage(questionImagePath)
                            questionImagePath = ""
                            questionImageName = null
                        },
                        pickTestTag = "author_pick_question_image",
                        removeTestTag = "author_remove_question_image"
                    )
                }

                // 2. Answer Options
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.author_answer_options),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.author_options_meta),
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // A / B / C / D Picker Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = CatapultTheme.extraColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.author_choose_correct),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CatapultConstants.OPTION_LETTERS.forEachIndexed { idx, letter ->
                                    val isSelected = correctIndex == idx
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { correctIndex = idx }
                                            .testTag("author_letter_pick_$letter"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) CatapultTheme.extraColors.success else CatapultTheme.extraColors.surfaceContainerLowest,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) CatapultTheme.extraColors.success else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = letter,
                                                style = MonoSmallStyle,
                                                color = if (isSelected) CatapultTheme.extraColors.onSuccess else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4 Option Rows
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatapultConstants.OPTION_LETTERS.forEachIndexed { idx, letter ->
                            val isCorrect = correctIndex == idx
                            val extra = CatapultTheme.extraColors
                            val cardBg = if (isCorrect) extra.highlightCorrectBg else extra.surfaceContainerLowest
                            val cardBorder = if (isCorrect) extra.highlightCorrectBorder else MaterialTheme.colorScheme.outlineVariant
                            val borderWidth = if (isCorrect) 2.dp else 1.dp

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = cardBg,
                                border = BorderStroke(borderWidth, cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(28.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isCorrect) extra.success else extra.surfaceContainerLow
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = letter,
                                                        style = MonoSmallStyle,
                                                        color = if (isCorrect) extra.onSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Text(
                                                text = when {
                                                    isCorrect -> "Correct Answer"
                                                    correctIndex == null -> "Option $letter"
                                                    else -> "Dummy Option"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCorrect) extra.highlightCorrectText else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { correctIndex = idx }
                                                .testTag("author_set_correct_$letter"),
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isCorrect) extra.success else extra.surfaceContainerLow
                                        ) {
                                            Text(
                                                text = if (isCorrect) "Correct" else "Set Correct",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCorrect) extra.onSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = optionTexts[idx],
                                        onValueChange = { optionTexts[idx] = it },
                                        placeholder = {
                                            Text(
                                                text = "Enter answer option $letter…",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = extra.surfaceContainerLowest,
                                            unfocusedContainerColor = extra.surfaceContainerLowest,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("author_option_input_$letter")
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Answer Explanation
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.author_explanation),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    RichEditorCard(
                        value = explanationValue,
                        onValueChange = { explanationValue = it },
                        placeholder = stringResource(R.string.author_explanation_placeholder),
                        onFormat = { cmd -> explanationValue = RichTextUtils.applyFormat(explanationValue, cmd) },
                        testTag = "author_explanation_input"
                    )

                    ImageUploadSlot(
                        label = explanationImageName ?: stringResource(R.string.author_add_exp_image),
                        imagePath = explanationImagePath,
                        onPickImage = {
                            explanationImagePicker.launch(
                                arrayOf("image/*", "image/webp", "image/jpeg", "image/png")
                            )
                        },
                        onRemoveImage = {
                            onDeleteLocalImage(explanationImagePath)
                            explanationImagePath = ""
                            explanationImageName = null
                        },
                        pickTestTag = "author_pick_explanation_image",
                        removeTestTag = "author_remove_explanation_image"
                    )
                }
            }

            // Bottom Actions
            CatapultBottomBar {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CatapultPrimaryButton(
                        text = stringResource(R.string.author_add_next),
                        leadingIcon = Icons.Default.AddCircle,
                        onClick = {
                            scope.launch {
                                val saved = persistCurrentIfValid()
                                if (saved) {
                                    scrollState.animateScrollTo(0)
                                    snackbarHostState.showSnackbar("Question saved")
                                } else {
                                    snackbarHostState.showSnackbar("Enter a question stem first")
                                }
                            }
                        },
                        testTag = "author_add_next_btn"
                    )
                    CatapultSecondaryButton(
                        text = stringResource(R.string.author_save_home),
                        onClick = {
                            scope.launch {
                                persistCurrentIfValid()
                                onNavigateBack()
                            }
                        },
                        testTag = "author_save_home_btn"
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 128.dp)
        )
    }
}

@Composable
private fun RichEditorCard(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    onFormat: (RichFormatCommand) -> Unit,
    testTag: String
) {
    val extra = CatapultTheme.extraColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extra.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column {
            // Formatting Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatToolbarIconButton(
                    icon = Icons.Default.FormatBold,
                    contentDescription = "Bold",
                    onClick = { onFormat(RichFormatCommand.BOLD) }
                )
                FormatToolbarIconButton(
                    icon = Icons.Default.FormatItalic,
                    contentDescription = "Italic",
                    onClick = { onFormat(RichFormatCommand.ITALIC) }
                )
                FormatToolbarIconButton(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "Bullet points",
                    onClick = { onFormat(RichFormatCommand.BULLET_LIST) }
                )
                FormatToolbarIconButton(
                    icon = Icons.Default.FormatListNumbered,
                    contentDescription = "Numbered points",
                    onClick = { onFormat(RichFormatCommand.NUMBERED_LIST) }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 112.dp)
                    .padding(16.dp)
            ) {
                if (value.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .testTag(testTag)
                )
            }
        }
    }
}

@Composable
private fun FormatToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ImageUploadSlot(
    label: String,
    imagePath: String,
    onPickImage: () -> Unit,
    onRemoveImage: () -> Unit,
    pickTestTag: String,
    removeTestTag: String
) {
    val extra = CatapultTheme.extraColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(extra.surfaceContainerLow)
                .drawBehind {
                    drawRoundRect(
                        color = borderColor,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }
                .clickable(onClick = onPickImage)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag(pickTestTag)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.author_browse),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (imagePath.isNotBlank()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                CatapultImagePreview(
                    imagePath = imagePath,
                    contentDescription = "Uploaded attachment preview"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onRemoveImage)
                        .testTag(removeTestTag),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove image",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun resolveDisplayFileName(context: Context, uri: Uri): String? {
    val queried = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()
    return queried?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
}
