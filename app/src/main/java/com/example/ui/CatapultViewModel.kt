package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatapultConstants
import com.example.data.CatapultDatabase
import com.example.data.QuestionEntity
import com.example.data.QuestionRepository
import com.example.data.UserPreferencesRepository
import com.example.data.UserPrefsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ReviseStatusFilter { ALL, CORRECT, INCORRECT }
enum class ReviseSortOrder { LAST_ATTEMPTED, QUESTION_NUMBER }

data class QuizConfigState(
    val selectedSubjects: Set<String> = CatapultConstants.DEFAULT_QUIZ_SUBJECTS,
    val selectedDifficulty: String = CatapultConstants.DEFAULT_DIFFICULTY,
    val selectedQtype: String = CatapultConstants.DEFAULT_QTYPE,
    val questionCount: Int = CatapultConstants.DEFAULT_QUESTION_COUNT,
    val repeatAnsweredQuestions: Boolean = false
)

data class ActiveQuizResult(
    val currentIdx: Int,
    val totalQuestions: Int,
    val selectedIdx: Int?,
    val question: QuestionEntity
)

data class QuizSessionState(
    val pool: List<QuestionEntity> = emptyList(),
    val currentIdx: Int = 0,
    val selectedIdx: Int? = null,
    val remainingSeconds: Int = CatapultConstants.DEFAULT_TIMER_SECONDS,
    val results: List<String> = emptyList(),
    val activeResult: ActiveQuizResult? = null,
    val isActive: Boolean = false
)

data class HomeStats(
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val dailyGoal: Int = CatapultConstants.DEFAULT_DAILY_GOAL,
    val goalPercent: Int = 0,
    val accuracyPercent: Int = 0,
    val remainingCount: Int = CatapultConstants.DEFAULT_DAILY_GOAL,
    val customCount: Int = 0,
    val solvedCount: Int = 0,
    val unsolvedCount: Int = 0,
    val totalBankCount: Int = 0
)

data class CatapultUiState(
    val isLoaded: Boolean = false,
    val prefs: UserPrefsState = UserPrefsState(),
    val questions: List<QuestionEntity> = emptyList(),
    val homeStats: HomeStats = HomeStats(),
    val quizConfig: QuizConfigState = QuizConfigState(),
    val quizSession: QuizSessionState = QuizSessionState(),
    val dataStatusMessage: String? = null,
    val clearStatusMessage: String? = null
)

class CatapultViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val database = CatapultDatabase.getInstance(application)
    private val repository = QuestionRepository(application, database.questionDao(), prefsRepo)

    private val quizConfigFlow = MutableStateFlow(QuizConfigState())
    private val quizSessionFlow = MutableStateFlow(QuizSessionState())
    private val dataStatusFlow = MutableStateFlow<String?>(null)
    private val clearStatusFlow = MutableStateFlow<String?>(null)
    private val isLoadedFlow = MutableStateFlow(false)

    private var timerJob: Job? = null

    val uiState: StateFlow<CatapultUiState> = combine(
        prefsRepo.prefsFlow,
        repository.allQuestions,
        quizConfigFlow,
        quizSessionFlow,
        combine(dataStatusFlow, clearStatusFlow, isLoadedFlow) { d, c, l -> Triple(d, c, l) }
    ) { prefs, questions, config, session, (dataMsg, clearMsg, loaded) ->
        val stats = computeHomeStats(questions, prefs, session)
        CatapultUiState(
            isLoaded = loaded,
            prefs = prefs,
            questions = questions,
            homeStats = stats,
            quizConfig = config,
            quizSession = session,
            dataStatusMessage = dataMsg,
            clearStatusMessage = clearMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CatapultUiState()
    )

    init {
        viewModelScope.launch {
            prefsRepo.prefsFlow.collect {
                isLoadedFlow.value = true
            }
        }
    }

    private fun computeHomeStats(
        questions: List<QuestionEntity>,
        prefs: UserPrefsState,
        session: QuizSessionState
    ): HomeStats {
        val totalBank = questions.size
        val solvedFromBank = questions.count { it.lastStatus == "correct" || it.lastStatus == "incorrect" }
        val correctFromBank = questions.count { it.lastStatus == "correct" }

        var sessionAttempted = 0
        var sessionCorrect = 0
        if (session.isActive) {
            session.results.forEach { status ->
                when (status) {
                    "correct" -> {
                        sessionAttempted++
                        sessionCorrect++
                    }
                    "incorrect" -> sessionAttempted++
                }
            }
        }

        val attemptedCount = maxOf(solvedFromBank, prefs.historyAttempted + sessionAttempted)
        val correctCount = maxOf(correctFromBank, prefs.historyCorrect + sessionCorrect)
        val accuracy = if (attemptedCount > 0) ((correctCount * 100f) / attemptedCount).roundToInt() else 0
        val goal = prefs.dailyGoal.coerceAtLeast(1)
        val pct = ((attemptedCount * 100f) / goal).roundToInt().coerceIn(0, 100)
        val remaining = (goal - attemptedCount).coerceAtLeast(0)
        val unsolved = (totalBank - solvedFromBank).coerceAtLeast(0)

        return HomeStats(
            attemptedCount = attemptedCount,
            correctCount = correctCount,
            dailyGoal = goal,
            goalPercent = pct,
            accuracyPercent = accuracy,
            remainingCount = remaining,
            customCount = totalBank,
            solvedCount = solvedFromBank,
            unsolvedCount = unsolved,
            totalBankCount = totalBank
        )
    }

    fun markSplashSeen() {
        viewModelScope.launch {
            prefsRepo.setSeenSplash(true)
        }
    }

    fun toggleDarkMode() {
        val next = !uiState.value.prefs.isDarkMode
        viewModelScope.launch {
            prefsRepo.setDarkMode(next)
        }
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkMode(dark)
        }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch {
            prefsRepo.setDailyGoal(goal)
        }
    }

    fun setTimerSeconds(seconds: Int) {
        viewModelScope.launch {
            prefsRepo.setTimerSeconds(seconds)
        }
    }

    suspend fun copyImageToStorage(uri: Uri): String? {
        return repository.copyImageFromUri(uri)
    }

    fun deleteLocalImage(path: String) {
        repository.deleteLocalImage(path)
    }

    fun updateAuthorSubject(subject: String) {
        viewModelScope.launch {
            prefsRepo.setLastAuthorSubject(subject)
        }
    }

    fun updateAuthorDifficulty(difficulty: String) {
        viewModelScope.launch {
            prefsRepo.setLastAuthorDifficulty(difficulty)
        }
    }

    fun updateAuthorQtype(qtype: String) {
        viewModelScope.launch {
            prefsRepo.setLastAuthorQtype(qtype)
        }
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
        prefsRepo.setLastAuthorSelections(topic, difficulty, qtype)
        return repository.saveCustomQuestion(
            topic = topic,
            difficulty = difficulty,
            qtype = qtype,
            stemHtml = stemHtml,
            questionImagePath = questionImagePath,
            options = options,
            correctIndex = correctIndex,
            rationaleHtml = rationaleHtml,
            explanationImagePath = explanationImagePath
        )
    }

    // Start Quizlet configuration
    fun toggleSubject(subject: String) {
        quizConfigFlow.update { cfg ->
            val next = cfg.selectedSubjects.toMutableSet()
            if (next.contains(subject)) {
                if (next.size > 1) next.remove(subject)
            } else {
                next.add(subject)
            }
            cfg.copy(selectedSubjects = next)
        }
    }

    fun toggleAllSubjects() {
        quizConfigFlow.update { cfg ->
            val all = CatapultConstants.ALL_SUBJECTS.toSet()
            if (cfg.selectedSubjects.size == all.size) {
                cfg.copy(selectedSubjects = setOf("Pharmacology"))
            } else {
                cfg.copy(selectedSubjects = all)
            }
        }
    }

    fun selectDifficulty(difficulty: String) {
        quizConfigFlow.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun selectQuestionType(qtype: String) {
        quizConfigFlow.update { it.copy(selectedQtype = qtype) }
    }

    fun setQuestionCount(count: Int) {
        quizConfigFlow.update { it.copy(questionCount = count.coerceIn(1, 100)) }
    }

    fun setRepeatAnsweredQuestions(repeat: Boolean) {
        quizConfigFlow.update { it.copy(repeatAnsweredQuestions = repeat) }
    }

    fun startQuizSession(): Boolean {
        val allQuestions = uiState.value.questions
        if (allQuestions.isEmpty()) return false

        val cfg = quizConfigFlow.value
        val eligibleQuestions = if (cfg.repeatAnsweredQuestions) {
            allQuestions
        } else {
            allQuestions.filter { q ->
                q.lastStatus != "correct" && q.lastStatus != "incorrect"
            }
        }
        if (eligibleQuestions.isEmpty()) return false

        val filtered = eligibleQuestions.filter { q ->
            val subjOk = cfg.selectedSubjects.isEmpty() || cfg.selectedSubjects.contains(q.topic)
            val diffOk = q.difficulty == cfg.selectedDifficulty
            val typeOk = cfg.selectedQtype == "Mixed" || q.qtype == cfg.selectedQtype
            subjOk && diffOk && typeOk
        }
        val pool = (if (filtered.isNotEmpty()) filtered else eligibleQuestions)
            .shuffled()
            .take(cfg.questionCount.coerceAtLeast(1))

        val initialTimer = uiState.value.prefs.timerSeconds
        quizSessionFlow.value = QuizSessionState(
            pool = pool,
            currentIdx = 0,
            selectedIdx = null,
            remainingSeconds = initialTimer,
            results = emptyList(),
            activeResult = null,
            isActive = true
        )
        startTimerCountdown()
        return true
    }

    fun selectOption(optionIdx: Int) {
        quizSessionFlow.update { session ->
            if (!session.isActive || session.activeResult != null) session
            else session.copy(selectedIdx = optionIdx)
        }
    }

    fun submitAnswer(forceTimeUp: Boolean = false, onSubmitted: () -> Unit) {
        val session = quizSessionFlow.value
        val question = session.pool.getOrNull(session.currentIdx) ?: return
        if (session.selectedIdx == null && !forceTimeUp) return

        stopTimer()
        val chosenIdx = if (forceTimeUp && session.selectedIdx == null) null else session.selectedIdx
        val status = when {
            chosenIdx == null -> "unattempted"
            chosenIdx == question.correctIndex -> "correct"
            else -> "incorrect"
        }

        val updatedResults = session.results.toMutableList()
        while (updatedResults.size <= session.currentIdx) {
            updatedResults.add("unattempted")
        }
        updatedResults[session.currentIdx] = status

        val resultPayload = ActiveQuizResult(
            currentIdx = session.currentIdx,
            totalQuestions = session.pool.size,
            selectedIdx = chosenIdx,
            question = question
        )

        quizSessionFlow.update {
            it.copy(
                results = updatedResults,
                activeResult = resultPayload
            )
        }

        viewModelScope.launch {
            repository.recordAttempt(question.id, status)
        }
        onSubmitted()
    }

    fun advanceFromAnswerResult(): Boolean {
        val session = quizSessionFlow.value
        val nextIdx = session.currentIdx + 1
        return if (nextIdx < session.pool.size) {
            val timerStart = uiState.value.prefs.timerSeconds
            quizSessionFlow.update {
                it.copy(
                    currentIdx = nextIdx,
                    selectedIdx = null,
                    remainingSeconds = timerStart,
                    activeResult = null
                )
            }
            startTimerCountdown()
            true
        } else {
            stopTimer()
            false
        }
    }

    fun resumeTimerIfQuestionActive() {
        val session = quizSessionFlow.value
        if (session.isActive && session.activeResult == null && session.pool.isNotEmpty() && timerJob == null) {
            startTimerCountdown()
        }
    }

    fun pauseTimer() {
        stopTimer()
    }

    fun finishAndCommitSession() {
        stopTimer()
        val session = quizSessionFlow.value
        val attempted = session.results.count { it == "correct" || it == "incorrect" }
        val correct = session.results.count { it == "correct" }
        quizSessionFlow.value = QuizSessionState()
        if (attempted > 0) {
            viewModelScope.launch {
                prefsRepo.addSessionHistory(attempted, correct)
            }
        }
    }

    fun abortQuizSession() {
        stopTimer()
        quizSessionFlow.value = QuizSessionState()
    }

    private fun startTimerCountdown() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val session = quizSessionFlow.value
                if (!session.isActive || session.activeResult != null) break
                val next = (session.remainingSeconds - 1).coerceAtLeast(0)
                quizSessionFlow.update { it.copy(remainingSeconds = next) }
                if (next == 0) {
                    submitAnswer(forceTimeUp = true, onSubmitted = {
                        // Navigation observer in QuestionScreen reacts to activeResult != null
                    })
                    break
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // Settings Backup & Reset
    fun importJson(uri: Uri) {
        viewModelScope.launch {
            val res = repository.importJsonFromUri(uri)
            dataStatusFlow.value = res.message
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val prefs = uiState.value.prefs
            val res = repository.exportJsonToUri(uri, prefs.dailyGoal, prefs.timerSeconds)
            dataStatusFlow.value = res.message
        }
    }

    fun importZip(uri: Uri) {
        viewModelScope.launch {
            val res = repository.importZipFromUri(uri)
            dataStatusFlow.value = res.message
        }
    }

    fun exportZip(uri: Uri) {
        viewModelScope.launch {
            val prefs = uiState.value.prefs
            val res = repository.exportZipToUri(uri, prefs.dailyGoal, prefs.timerSeconds)
            dataStatusFlow.value = res.message
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            stopTimer()
            quizSessionFlow.value = QuizSessionState()
            val deleted = repository.clearAllData()
            clearStatusFlow.value = "Deleted $deleted questions and cleared quiz progress."
        }
    }

    fun clearStatusBanners() {
        dataStatusFlow.value = null
        clearStatusFlow.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
