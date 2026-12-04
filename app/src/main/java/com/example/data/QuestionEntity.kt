package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val questionNumber: Int,
    val topic: String,
    val difficulty: String,
    val qtype: String,
    val stem: String,
    val questionImagePath: String = "",
    val prompt: String = "Choose the single best answer:",
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val rationaleTitle: String = "Custom Explanation",
    val rationaleBody: String,
    val explanationImagePath: String = "",
    val lastStatus: String = "", // "", "correct", "incorrect", "unattempted"
    val lastAttemptedAt: Long? = null
) {
    fun options(): List<String> = listOf(optionA, optionB, optionC, optionD)
}
