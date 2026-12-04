package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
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
import kotlin.math.roundToInt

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
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }

            var sampleSize = 1
            if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                val halfW = boundsOpts.outWidth / 2
                val halfH = boundsOpts.outHeight / 2
                while (halfW / sampleSize >= MAX_IMAGE_DIMENSION || halfH / sampleSize >= MAX_IMAGE_DIMENSION) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            var decoded: Bitmap? = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }

            var exifAlreadyApplied = false
            if (decoded == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                decoded = runCatching {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val w = info.size.width
                        val h = info.size.height
                        val maxSide = maxOf(w, h)
                        if (maxSide > MAX_IMAGE_DIMENSION && maxSide > 0) {
                            val scale = MAX_IMAGE_DIMENSION.toFloat() / maxSide
                            decoder.setTargetSize(
                                (w * scale).roundToInt().coerceAtLeast(1),
                                (h * scale).roundToInt().coerceAtLeast(1)
                            )
                        }
                    }
                }.getOrNull()
                exifAlreadyApplied = decoded != null
            }

            val initialBitmap = decoded ?: return@withContext null
            var current = if (!exifAlreadyApplied) {
                applyExifOrientation(initialBitmap, orientation)
            } else {
                initialBitmap
            }
            if (current !== initialBitmap) {
                initialBitmap.recycle()
            }

            val maxSide = maxOf(current.width, current.height)
            if (maxSide > MAX_IMAGE_DIMENSION && maxSide > 0) {
                val scale = MAX_IMAGE_DIMENSION.toFloat() / maxSide
                val targetW = (current.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (current.height * scale).roundToInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(current, targetW, targetH, true)
                if (scaled !== current) {
                    current.recycle()
                    current = scaled
                }
            }

            val needsFlattenOrConvert = current.hasAlpha() ||
                (current.config != Bitmap.Config.ARGB_8888 && current.config != Bitmap.Config.RGB_565)
            if (needsFlattenOrConvert) {
                val flattened = Bitmap.createBitmap(
                    current.width,
                    current.height,
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(flattened)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(current, 0f, 0f, null)
                current.recycle()
                current = flattened
            }

            val baos = ByteArrayOutputStream()
            var quality = INITIAL_JPEG_QUALITY
            current.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            while (baos.size() > MAX_JPEG_BYTES && quality > MIN_JPEG_QUALITY) {
                baos.reset()
                quality = (quality - 7).coerceAtLeast(MIN_JPEG_QUALITY)
                current.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            }
            current.recycle()

            val dest = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
            dest.writeBytes(baos.toByteArray())
            dest.absolutePath
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private companion object {
        const val MAX_IMAGE_DIMENSION = 1600
        const val INITIAL_JPEG_QUALITY = 82
        const val MIN_JPEG_QUALITY = 60
        const val MAX_JPEG_BYTES = 450 * 1024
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
            val ext = when {
                header.contains("png", ignoreCase = true) -> "png"
                header.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }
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
            val mime = when {
                file.extension.equals("png", ignoreCase = true) -> "image/png"
                file.extension.equals("webp", ignoreCase = true) -> "image/webp"
                else -> "image/jpeg"
            }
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
