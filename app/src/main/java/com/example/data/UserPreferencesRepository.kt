package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "catapult_prefs")

data class UserPrefsState(
    val seenSplash: Boolean = false,
    val isDarkMode: Boolean = false,
    val dailyGoal: Int = CatapultConstants.DEFAULT_DAILY_GOAL,
    val timerSeconds: Int = CatapultConstants.DEFAULT_TIMER_SECONDS,
    val nextQuestionNumber: Int = 1,
    val historyAttempted: Int = 0,
    val historyCorrect: Int = 0,
    val lastAuthorSubject: String = "Pharmacology",
    val lastAuthorDifficulty: String = CatapultConstants.DEFAULT_DIFFICULTY,
    val lastAuthorQtype: String = CatapultConstants.DEFAULT_QTYPE
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SEEN_SPLASH = booleanPreferencesKey("seen_splash")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val TIMER_SECONDS = intPreferencesKey("timer_seconds")
        val NEXT_QUESTION_NUMBER = intPreferencesKey("next_question_number")
        val HISTORY_ATTEMPTED = intPreferencesKey("history_attempted")
        val HISTORY_CORRECT = intPreferencesKey("history_correct")
        val LAST_AUTHOR_SUBJECT = stringPreferencesKey("last_author_subject")
        val LAST_AUTHOR_DIFFICULTY = stringPreferencesKey("last_author_difficulty")
        val LAST_AUTHOR_QTYPE = stringPreferencesKey("last_author_qtype")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { prefs ->
        UserPrefsState(
            seenSplash = prefs[Keys.SEEN_SPLASH] ?: false,
            isDarkMode = prefs[Keys.DARK_MODE] ?: false,
            dailyGoal = (prefs[Keys.DAILY_GOAL] ?: CatapultConstants.DEFAULT_DAILY_GOAL).coerceIn(1, 10000),
            timerSeconds = (prefs[Keys.TIMER_SECONDS] ?: CatapultConstants.DEFAULT_TIMER_SECONDS).coerceIn(5, 600),
            nextQuestionNumber = (prefs[Keys.NEXT_QUESTION_NUMBER] ?: 1).coerceAtLeast(1),
            historyAttempted = (prefs[Keys.HISTORY_ATTEMPTED] ?: 0).coerceAtLeast(0),
            historyCorrect = (prefs[Keys.HISTORY_CORRECT] ?: 0).coerceAtLeast(0),
            lastAuthorSubject = prefs[Keys.LAST_AUTHOR_SUBJECT]
                ?.takeIf { it in CatapultConstants.ALL_SUBJECTS } ?: "Pharmacology",
            lastAuthorDifficulty = prefs[Keys.LAST_AUTHOR_DIFFICULTY]
                ?.takeIf { it in CatapultConstants.DIFFICULTIES } ?: CatapultConstants.DEFAULT_DIFFICULTY,
            lastAuthorQtype = prefs[Keys.LAST_AUTHOR_QTYPE]
                ?.takeIf { it in CatapultConstants.QUESTION_TYPES } ?: CatapultConstants.DEFAULT_QTYPE
        )
    }

    suspend fun setSeenSplash(seen: Boolean) {
        context.dataStore.edit { it[Keys.SEEN_SPLASH] = seen }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(1, 10000) }
    }

    suspend fun setTimerSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.TIMER_SECONDS] = seconds.coerceIn(5, 600) }
    }

    suspend fun setNextQuestionNumber(nextNum: Int) {
        context.dataStore.edit { it[Keys.NEXT_QUESTION_NUMBER] = nextNum.coerceAtLeast(1) }
    }

    suspend fun addSessionHistory(attemptedDelta: Int, correctDelta: Int) {
        if (attemptedDelta <= 0) return
        context.dataStore.edit { prefs ->
            val currentAttempted = prefs[Keys.HISTORY_ATTEMPTED] ?: 0
            val currentCorrect = prefs[Keys.HISTORY_CORRECT] ?: 0
            prefs[Keys.HISTORY_ATTEMPTED] = currentAttempted + attemptedDelta
            prefs[Keys.HISTORY_CORRECT] = currentCorrect + correctDelta
        }
    }

    suspend fun setLastAuthorSubject(subject: String) {
        context.dataStore.edit { it[Keys.LAST_AUTHOR_SUBJECT] = subject }
    }

    suspend fun setLastAuthorDifficulty(difficulty: String) {
        context.dataStore.edit { it[Keys.LAST_AUTHOR_DIFFICULTY] = difficulty }
    }

    suspend fun setLastAuthorQtype(qtype: String) {
        context.dataStore.edit { it[Keys.LAST_AUTHOR_QTYPE] = qtype }
    }

    suspend fun setLastAuthorSelections(subject: String, difficulty: String, qtype: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_AUTHOR_SUBJECT] = subject
            prefs[Keys.LAST_AUTHOR_DIFFICULTY] = difficulty
            prefs[Keys.LAST_AUTHOR_QTYPE] = qtype
        }
    }

    suspend fun clearBankProgress() {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEXT_QUESTION_NUMBER] = 1
            prefs[Keys.HISTORY_ATTEMPTED] = 0
            prefs[Keys.HISTORY_CORRECT] = 0
        }
    }
}
