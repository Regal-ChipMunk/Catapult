package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY questionNumber ASC, id ASC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions ORDER BY questionNumber ASC, id ASC")
    suspend fun getAllQuestionsOnce(): List<QuestionEntity>

    @Query("SELECT MAX(questionNumber) FROM questions")
    suspend fun getMaxQuestionNumber(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: QuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Query("UPDATE questions SET lastStatus = :status, lastAttemptedAt = :attemptedAt WHERE id = :id")
    suspend fun updateQuestionAttempt(id: Long, status: String, attemptedAt: Long)

    @Query("DELETE FROM questions")
    suspend fun deleteAllQuestions()
}
