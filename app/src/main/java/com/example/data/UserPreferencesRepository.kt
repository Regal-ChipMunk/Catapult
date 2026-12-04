package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
    val lastAuthorQtype: String = CatapultConstants.DEFAULT_QTYPE,
    val lastQuizSubjects: Set<String> = CatapultConstants.DEFAULT_QUIZ_SUBJECTS,
    val lastQuizDifficulties: Set<String> = setOf(CatapultConstants.DEFAULT_DIFFICULTY),
    val lastQuizQtypes: Set<String> = setOf(CatapultConstants.DEFAULT_QTYPE),
    val lastQuizQuestionCount: Int = CatapultConstants.DEFAULT_QUESTION_COUNT,
    val reviseStatusFilter: String = "ALL",
    val reviseSubject: String = "all",
    val reviseDifficulty: String = "all",
    val reviseQtype: String = "all",
    val reviseSortOrder: String = "LAST_ATTEMPTED",
    val studySubject: String = "all",
    val studyDifficulty: String = "all",
    val studyQtype: String = "all"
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
        val LAST_QUIZ_SUBJECTS = stringSetPreferencesKey("last_quiz_subjects")
        val LAST_QUIZ_DIFFICULTIES = stringSetPreferencesKey("last_quiz_difficulties")
        val LAST_QUIZ_QTYPES = stringSetPreferencesKey("last_quiz_qtypes")
        val LAST_QUIZ_QUESTION_COUNT = intPreferencesKey("last_quiz_question_count")
        val REVISE_STATUS_FILTER = stringPreferencesKey("revise_status_filter")
        val REVISE_SUBJECT = stringPreferencesKey("revise_subject")
        val REVISE_DIFFICULTY = stringPreferencesKey("revise_difficulty")
        val REVISE_QTYPE = stringPreferencesKey("revise_qtype")
        val REVISE_SORT_ORDER = stringPreferencesKey("revise_sort_order")
        val STUDY_SUBJECT = stringPreferencesKey("study_subject")
        val STUDY_DIFFICULTY = stringPreferencesKey("study_difficulty")
        val STUDY_QTYPE = stringPreferencesKey("study_qtype")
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
                ?.takeIf { it in CatapultConstants.QUESTION_TYPES } ?: CatapultConstants.DEFAULT_QTYPE,
            lastQuizSubjects = prefs[Keys.LAST_QUIZ_SUBJECTS]
                ?.filter { it in CatapultConstants.ALL_SUBJECTS }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: CatapultConstants.DEFAULT_QUIZ_SUBJECTS,
            lastQuizDifficulties = prefs[Keys.LAST_QUIZ_DIFFICULTIES]
                ?.filter { it in CatapultConstants.DIFFICULTIES }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: setOf(CatapultConstants.DEFAULT_DIFFICULTY),
            lastQuizQtypes = prefs[Keys.LAST_QUIZ_QTYPES]
                ?.filter { it in CatapultConstants.QUESTION_TYPES }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: setOf(CatapultConstants.DEFAULT_QTYPE),
            lastQuizQuestionCount = (prefs[Keys.LAST_QUIZ_QUESTION_COUNT] ?: CatapultConstants.DEFAULT_QUESTION_COUNT)
                .coerceIn(1, 100),
            reviseStatusFilter = prefs[Keys.REVISE_STATUS_FILTER]
                ?.takeIf { it == "ALL" || it == "CORRECT" || it == "INCORRECT" } ?: "ALL",
            reviseSubject = prefs[Keys.REVISE_SUBJECT]
                ?.takeIf { it == "all" || it in CatapultConstants.ALL_SUBJECTS } ?: "all",
            reviseDifficulty = prefs[Keys.REVISE_DIFFICULTY]
                ?.takeIf { it == "all" || it in CatapultConstants.DIFFICULTIES } ?: "all",
            reviseQtype = prefs[Keys.REVISE_QTYPE]
                ?.takeIf { it == "all" || it in CatapultConstants.QUESTION_TYPES } ?: "all",
            reviseSortOrder = prefs[Keys.REVISE_SORT_ORDER]
                ?.takeIf { it == "LAST_ATTEMPTED" || it == "QUESTION_NUMBER" } ?: "LAST_ATTEMPTED",
            studySubject = prefs[Keys.STUDY_SUBJECT]
                ?.takeIf { it == "all" || it in CatapultConstants.ALL_SUBJECTS } ?: "all",
            studyDifficulty = prefs[Keys.STUDY_DIFFICULTY]
                ?.takeIf { it == "all" || it in CatapultConstants.DIFFICULTIES } ?: "all",
            studyQtype = prefs[Keys.STUDY_QTYPE]
                ?.takeIf { it == "all" || it in CatapultConstants.QUESTION_TYPES } ?: "all"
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

    suspend fun setLastQuizSubjects(subjects: Set<String>) {
        context.dataStore.edit { it[Keys.LAST_QUIZ_SUBJECTS] = subjects.toSet() }
    }

    suspend fun setLastQuizDifficulties(difficulties: Set<String>) {
        context.dataStore.edit { it[Keys.LAST_QUIZ_DIFFICULTIES] = difficulties.toSet() }
    }

    suspend fun setLastQuizQtypes(qtypes: Set<String>) {
        context.dataStore.edit { it[Keys.LAST_QUIZ_QTYPES] = qtypes.toSet() }
    }

    suspend fun setLastQuizQuestionCount(count: Int) {
        context.dataStore.edit { it[Keys.LAST_QUIZ_QUESTION_COUNT] = count.coerceIn(1, 100) }
    }

    suspend fun setLastQuizSelections(
        subjects: Set<String>,
        difficulties: Set<String>,
        qtypes: Set<String>,
        questionCount: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_QUIZ_SUBJECTS] = subjects.toSet()
            prefs[Keys.LAST_QUIZ_DIFFICULTIES] = difficulties.toSet()
            prefs[Keys.LAST_QUIZ_QTYPES] = qtypes.toSet()
            prefs[Keys.LAST_QUIZ_QUESTION_COUNT] = questionCount.coerceIn(1, 100)
        }
    }

    suspend fun setReviseStatusFilter(status: String) {
        context.dataStore.edit { it[Keys.REVISE_STATUS_FILTER] = status }
    }

    suspend fun setReviseSubject(subject: String) {
        context.dataStore.edit { it[Keys.REVISE_SUBJECT] = subject }
    }

    suspend fun setReviseDifficulty(difficulty: String) {
        context.dataStore.edit { it[Keys.REVISE_DIFFICULTY] = difficulty }
    }

    suspend fun setReviseQtype(qtype: String) {
        context.dataStore.edit { it[Keys.REVISE_QTYPE] = qtype }
    }

    suspend fun setReviseSortOrder(sortOrder: String) {
        context.dataStore.edit { it[Keys.REVISE_SORT_ORDER] = sortOrder }
    }

    suspend fun setStudySubject(subject: String) {
        context.dataStore.edit { it[Keys.STUDY_SUBJECT] = subject }
    }

    suspend fun setStudyDifficulty(difficulty: String) {
        context.dataStore.edit { it[Keys.STUDY_DIFFICULTY] = difficulty }
    }

    suspend fun setStudyQtype(qtype: String) {
        context.dataStore.edit { it[Keys.STUDY_QTYPE] = qtype }
    }

    suspend fun clearBankProgress() {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEXT_QUESTION_NUMBER] = 1
            prefs[Keys.HISTORY_ATTEMPTED] = 0
            prefs[Keys.HISTORY_CORRECT] = 0
        }
    }
}
