package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CatapultBackupPayload(
    val app: String = "Catapult",
    val format: String? = null,
    val version: Int = 1,
    val nextQuestionNumber: Int = 1,
    val dailyGoal: Int = CatapultConstants.DEFAULT_DAILY_GOAL,
    val timerSeconds: Int = CatapultConstants.DEFAULT_TIMER_SECONDS,
    val imageCount: Int? = null,
    val questions: List<BackupQuestion> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupQuestion(
    val questionNumber: Int? = null,
    val topic: String? = null,
    val difficulty: String? = null,
    val qtype: String? = null,
    val stem: String? = null,
    val questionImage: String? = null,
    val prompt: String? = null,
    val options: List<String>? = null,
    val correctIndex: Int? = null,
    val rationaleTitle: String? = null,
    val rationaleBody: String? = null,
    val explanationImage: String? = null,
    val lastStatus: String? = null,
    val lastAttemptedAt: Long? = null
)
