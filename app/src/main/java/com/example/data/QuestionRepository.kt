package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportResult(
    val added: Int,
    val startNum: Int,
    val endNum: Int,
    val message: String
)

data class ExportResult(
    val questionCount: Int,
    val imageCount: Int,
    val message: String
)

class QuestionRepository(
    private val context: Context,
    private val questionDao: QuestionDao,
    private val prefsRepo: UserPreferencesRepository
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(CatapultBackupPayload::class.java).indent("  ")
    private val listAdapter = moshi.adapter<List<BackupQuestion>>(
        Types.newParameterizedType(List::class.java, BackupQuestion::class.java)
    )

    private val imagesDir: File
        get() = File(context.filesDir, "catapult_images").apply { if (!exists()) mkdirs() }

    val allQuestions: Flow<List<QuestionEntity>> = questionDao.observeAllQuestions()

    suspend fun getAllQuestionsOnce(): List<QuestionEntity> = questionDao.getAllQuestionsOnce()

    suspend fun getNextQuestionNumber(): Int {
        val prefs = prefsRepo.prefsFlow.first()
        val maxInDb = questionDao.getMaxQuestionNumber() ?: 0
        return maxOf(prefs.nextQuestionNumber, maxInDb + 1, 1)
    }

    suspend fun saveCustomQuestion(
        topic: String,
        difficulty: String,
        qtype: String,
        stemHtml: String,
        questionImagePath: String,
        options: List<String>,
        correctIndex: Int,
        rationaleHtml: String,
        explanationImagePath: String
    ): Int {
        val qNum = getNextQuestionNumber()
        val letters = CatapultConstants.OPTION_LETTERS
        val normalizedOpts = List(4) { i ->
            options.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() } ?: "Option ${letters[i]}"
        }
        val entity = QuestionEntity(
            questionNumber = qNum,
            topic = topic,
            difficulty = difficulty,
            qtype = qtype,
            stem = stemHtml,
            questionImagePath = questionImagePath,
            prompt = "Choose the single best answer:",
            optionA = normalizedOpts[0],
            optionB = normalizedOpts[1],
            optionC = normalizedOpts[2],
            optionD = normalizedOpts[3],
            correctIndex = correctIndex.coerceIn(0, 3),
            rationaleTitle = "Custom Explanation",
            rationaleBody = rationaleHtml.ifBlank { "Explanation provided by author." },
            explanationImagePath = explanationImagePath
        )
        questionDao.insertQuestion(entity)
        val next = qNum + 1
        prefsRepo.setNextQuestionNumber(next)
        return next
    }

    suspend fun recordAttempt(questionId: Long, status: String) {
        questionDao.updateQuestionAttempt(
            id = questionId,
            status = status,
            attemptedAt = System.currentTimeMillis()
        )
    }

    suspend fun copyImageFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = when {
                mime.contains("png", ignoreCase = true) -> "png"
                else -> "jpg"
            }
            val dest = File(imagesDir, "img_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

    fun deleteLocalImage(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == imagesDir.absolutePath) {
                file.delete()
            }
        }
    }

    suspend fun clearAllData(): Int = withContext(Dispatchers.IO) {
        val count = questionDao.getAllQuestionsOnce().size
        questionDao.deleteAllQuestions()
        prefsRepo.clearBankProgress()
        imagesDir.listFiles()?.forEach { it.delete() }
        count
    }

    suspend fun importJsonFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(uri) ?: "backup.json"
        val rawText = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull() ?: return@withContext ImportResult(0, 0, 0, "Could not read $fileName")

        val incoming = parseQuestionsFromJson(rawText)
            ?: return@withContext ImportResult(0, 0, 0, "Invalid .json file: $fileName")

        val result = mergeIncomingQuestions(incoming, extractedImages = emptyMap())
        if (result.added > 0) {
            ImportResult(
                result.added,
                result.startNum,
                result.endNum,
                "Imported ${result.added} questions (#${result.startNum}–#${result.endNum}) from $fileName"
            )
        } else {
            ImportResult(0, 0, 0, "No valid questions found in $fileName")
        }
    }

    suspend fun exportJsonToUri(uri: Uri, dailyGoal: Int, timerSeconds: Int): ExportResult =
        withContext(Dispatchers.IO) {
            val questions = questionDao.getAllQuestionsOnce()
            val nextNum = getNextQuestionNumber()
            var imageCount = 0
            val backupList = questions.map { q ->
                val qDataUri = encodeFileAsDataUri(q.questionImagePath).also { if (it.isNotEmpty()) imageCount++ }
                val eDataUri = encodeFileAsDataUri(q.explanationImagePath).also { if (it.isNotEmpty()) imageCount++ }
                BackupQuestion(
                    questionNumber = q.questionNumber,
                    topic = q.topic,
                    difficulty = q.difficulty,
                    qtype = q.qtype,
                    stem = q.stem,
                    questionImage = qDataUri,
                    prompt = q.prompt,
                    options = q.options(),
                    correctIndex = q.correctIndex,
                    rationaleTitle = q.rationaleTitle,
                    rationaleBody = q.rationaleBody,
                    explanationImage = eDataUri,
                    lastStatus = q.lastStatus,
                    lastAttemptedAt = q.lastAttemptedAt
                )
            }
            val payload = CatapultBackupPayload(
                app = "Catapult",
                version = 1,
                nextQuestionNumber = nextNum,
                dailyGoal = dailyGoal,
                timerSeconds = timerSeconds,
                questions = backupList
            )
            val json = payloadAdapter.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(json)
            }
            val fileName = resolveFileName(uri) ?: "catapult-quizzes.json"
            ExportResult(
                questionCount = questions.size,
                imageCount = imageCount,
                message = "Exported ${questions.size} questions to $fileName"
            )
        }

    suspend fun importZipFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(uri) ?: "backup.zip"
        var jsonContent: String? = null
        val extractedImages = mutableMapOf<String, String>()

        val readOk = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val entryName = entry.name.replace("\\", "/").trimStart('/')
                            val bytes = zis.readBytes()
                            if (entryName.endsWith(".json", ignoreCase = true)) {
                                if (jsonContent == null || entryName.endsWith("questions.json", ignoreCase = true)) {
                                    jsonContent = bytes.toString(Charsets.UTF_8)
                                }
                            } else if (isImageFileName(entryName)) {
                                val ext = entryName.substringAfterLast('.', "jpg")
                                val savedFile = File(imagesDir, "zip_${UUID.randomUUID()}.$ext")
                                savedFile.writeBytes(bytes)
                                extractedImages[entryName] = savedFile.absolutePath
                                extractedImages[entryName.substringAfterLast('/')] = savedFile.absolutePath
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
        }.isSuccess

        if (!readOk || jsonContent == null) {
            return@withContext ImportResult(0, 0, 0, "Could not read .zip archive: $fileName")
        }

        val incoming = parseQuestionsFromJson(jsonContent!!)
            ?: return@withContext ImportResult(0, 0, 0, "No valid questions.json found in $fileName")

        val result = mergeIncomingQuestions(incoming, extractedImages)
        if (result.added > 0) {
            ImportResult(
                result.added,
                result.startNum,
                result.endNum,
                "Imported ${result.added} questions (#${result.startNum}–#${result.endNum}) from $fileName"
            )
        } else {
            ImportResult(0, 0, 0, "No valid questions found in $fileName")
        }
    }

    suspend fun exportZipToUri(uri: Uri, dailyGoal: Int, timerSeconds: Int): ExportResult =
        withContext(Dispatchers.IO) {
            val questions = questionDao.getAllQuestionsOnce()
            val nextNum = getNextQuestionNumber()
            var imageCount = 0

            val backupList = mutableListOf<BackupQuestion>()
            val zipImages = mutableListOf<Pair<String, File>>()

            questions.forEachIndexed { idx, q ->
                var qZipPath = ""
                val qFile = q.questionImagePath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (qFile != null && qFile.exists()) {
                    val ext = qFile.extension.ifBlank { "jpg" }
                    qZipPath = "images/q_${q.questionNumber}_$idx.$ext"
                    zipImages.add(qZipPath to qFile)
                    imageCount++
                }

                var eZipPath = ""
                val eFile = q.explanationImagePath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (eFile != null && eFile.exists()) {
                    val ext = eFile.extension.ifBlank { "jpg" }
                    eZipPath = "images/e_${q.questionNumber}_$idx.$ext"
                    zipImages.add(eZipPath to eFile)
                    imageCount++
                }

                backupList.add(
                    BackupQuestion(
                        questionNumber = q.questionNumber,
                        topic = q.topic,
                        difficulty = q.difficulty,
                        qtype = q.qtype,
                        stem = q.stem,
                        questionImage = qZipPath,
                        prompt = q.prompt,
                        options = q.options(),
                        correctIndex = q.correctIndex,
                        rationaleTitle = q.rationaleTitle,
                        rationaleBody = q.rationaleBody,
                        explanationImage = eZipPath,
                        lastStatus = q.lastStatus,
                        lastAttemptedAt = q.lastAttemptedAt
                    )
                )
            }

            val payload = CatapultBackupPayload(
                app = "Catapult",
                format = "zip-bundle",
                version = 1,
                nextQuestionNumber = nextNum,
                dailyGoal = dailyGoal,
                timerSeconds = timerSeconds,
                imageCount = imageCount,
                questions = backupList
            )
            val jsonBytes = payloadAdapter.toJson(payload).toByteArray(Charsets.UTF_8)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(out).use { zos ->
                    zos.putNextEntry(ZipEntry("questions.json"))
                    zos.write(jsonBytes)
                    zos.closeEntry()

                    zipImages.forEach { (entryPath, file) ->
                        zos.putNextEntry(ZipEntry(entryPath))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }

            val fileName = resolveFileName(uri) ?: "catapult-backup.zip"
            ExportResult(
                questionCount = questions.size,
                imageCount = imageCount,
                message = "Exported ${questions.size} questions & $imageCount images to $fileName"
            )
        }

    private fun parseQuestionsFromJson(rawText: String): List<BackupQuestion>? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            if (trimmed.startsWith("[")) {
                listAdapter.fromJson(trimmed)
            } else {
                payloadAdapter.fromJson(trimmed)?.questions
            }
        }.getOrNull()
    }

    private suspend fun mergeIncomingQuestions(
        incoming: List<BackupQuestion>,
        extractedImages: Map<String, String>
    ): ImportResult {
        var nextNum = getNextQuestionNumber()
        val startNum = nextNum
        var added = 0
        val toInsert = mutableListOf<QuestionEntity>()

        incoming.forEach { item ->
            val stem = item.stem?.trim().orEmpty()
            val opts = item.options
            if (stem.isEmpty() || opts == null || opts.size != 4) return@forEach

            val qImgPath = resolveIncomingImage(item.questionImage, extractedImages)
            val eImgPath = resolveIncomingImage(item.explanationImage, extractedImages)
            val topic = item.topic?.takeIf { it.isNotBlank() } ?: "Pharmacology"
            val difficulty = item.difficulty?.takeIf { it.isNotBlank() } ?: CatapultConstants.DEFAULT_DIFFICULTY
            val qtype = item.qtype?.takeIf { it.isNotBlank() } ?: CatapultConstants.DEFAULT_QTYPE

            toInsert.add(
                QuestionEntity(
                    questionNumber = nextNum++,
                    topic = topic,
                    difficulty = difficulty,
                    qtype = qtype,
                    stem = stem,
                    questionImagePath = qImgPath,
                    prompt = item.prompt?.takeIf { it.isNotBlank() } ?: "Choose the single best answer:",
                    optionA = opts[0],
                    optionB = opts[1],
                    optionC = opts[2],
                    optionD = opts[3],
                    correctIndex = (item.correctIndex ?: 0).coerceIn(0, 3),
                    rationaleTitle = item.rationaleTitle?.takeIf { it.isNotBlank() } ?: "Answer Explanation",
                    rationaleBody = item.rationaleBody.orEmpty(),
                    explanationImagePath = eImgPath,
                    lastStatus = item.lastStatus.orEmpty(),
                    lastAttemptedAt = item.lastAttemptedAt
                )
            )
            added++
        }

        if (toInsert.isNotEmpty()) {
            questionDao.insertQuestions(toInsert)
            prefsRepo.setNextQuestionNumber(nextNum)
        }
        return ImportResult(added, startNum, nextNum - 1, "")
    }

    private fun resolveIncomingImage(
        rawValue: String?,
        extractedImages: Map<String, String>
    ): String {
        val value = rawValue?.trim().orEmpty()
        if (value.isEmpty()) return ""
        if (value.startsWith("data:image/", ignoreCase = true)) {
            return decodeDataUriToLocalFile(value).orEmpty()
        }
        val normalized = value.replace("\\", "/").trimStart('/')
        extractedImages[normalized]?.let { return it }
        extractedImages[normalized.substringAfterLast('/')]?.let { return it }
        return ""
    }

    private fun decodeDataUriToLocalFile(dataUri: String): String? {
        return runCatching {
            val commaIdx = dataUri.indexOf(',')
            if (commaIdx <= 0) return null
            val header = dataUri.substring(0, commaIdx)
            val base64Body = dataUri.substring(commaIdx + 1)
            val ext = if (header.contains("png", ignoreCase = true)) "png" else "jpg"
            val bytes = Base64.decode(base64Body, Base64.DEFAULT)
            val dest = File(imagesDir, "imp_${UUID.randomUUID()}.$ext")
            dest.writeBytes(bytes)
            dest.absolutePath
        }.getOrNull()
    }

    private fun encodeFileAsDataUri(path: String): String {
        if (path.isBlank()) return ""
        val file = File(path)
        if (!file.exists()) return ""
        return runCatching {
            val mime = if (file.extension.equals("png", ignoreCase = true)) "image/png" else "image/jpeg"
            val bytes = file.readBytes()
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:$mime;base64,$encoded"
        }.getOrDefault("")
    }

    private fun isImageFileName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
    }

    private fun resolveFileName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
