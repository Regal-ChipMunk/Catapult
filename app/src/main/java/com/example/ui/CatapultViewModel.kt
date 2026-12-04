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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ReviseStatusFilter { ALL, CORRECT, INCORRECT }
enum class ReviseSortOrder { LAST_ATTEMPTED, QUESTION_NUMBER }

data class QuizConfigState(
    val selectedSubjects: Set<String> = CatapultConstants.DEFAULT_QUIZ_SUBJECTS,
    val selectedDifficulties: Set<String> = setOf(CatapultConstants.DEFAULT_DIFFICULTY),
    val selectedQtypes: Set<String> = setOf(CatapultConstants.DEFAULT_QTYPE),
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

data class ReviseFilterState(
    val statusFilter: ReviseStatusFilter = ReviseStatusFilter.ALL,
    val selectedSubject: String = "all",
    val selectedDifficulty: String = "all",
    val selectedQtype: String = "all",
    val sortOrder: ReviseSortOrder = ReviseSortOrder.LAST_ATTEMPTED
)

data class StudyFilterState(
    val selectedSubject: String = "all",
    val selectedDifficulty: String = "all",
    val selectedQtype: String = "all"
)

data class CatapultUiState(
    val isLoaded: Boolean = false,
    val prefs: UserPrefsState = UserPrefsState(),
    val questions: List<QuestionEntity> = emptyList(),
    val homeStats: HomeStats = HomeStats(),
    val quizConfig: QuizConfigState = QuizConfigState(),
    val quizSession: QuizSessionState = QuizSessionState(),
    val reviseFilter: ReviseFilterState = ReviseFilterState(),
    val studyFilter: StudyFilterState = StudyFilterState(),
    val dataStatusMessage: String? = null,
    val clearStatusMessage: String? = null
)

class CatapultViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val database = CatapultDatabase.getInstance(application)
    private val repository = QuestionRepository(application, database.questionDao(), prefsRepo)

    private val quizConfigFlow = MutableStateFlow(QuizConfigState())
    private val quizSessionFlow = MutableStateFlow(QuizSessionState())
    private val reviseFilterFlow = MutableStateFlow(ReviseFilterState())
    private val studyFilterFlow = MutableStateFlow(StudyFilterState())
    private val dataStatusFlow = MutableStateFlow<String?>(null)
    private val clearStatusFlow = MutableStateFlow<String?>(null)
    private val isLoadedFlow = MutableStateFlow(false)

    private var timerJob: Job? = null

    val uiState: StateFlow<CatapultUiState> = combine(
        prefsRepo.prefsFlow,
        repository.allQuestions,
        combine(quizConfigFlow, reviseFilterFlow, studyFilterFlow) { cfg, rev, stu -> Triple(cfg, rev, stu) },
        quizSessionFlow,
        combine(dataStatusFlow, clearStatusFlow, isLoadedFlow) { d, c, l -> Triple(d, c, l) }
    ) { prefs, questions, (config, revise, study), session, (dataMsg, clearMsg, loaded) ->
        val stats = computeHomeStats(questions, prefs, session)
        CatapultUiState(
            isLoaded = loaded,
            prefs = prefs,
            questions = questions,
            homeStats = stats,
            quizConfig = config,
            quizSession = session,
            reviseFilter = revise,
            studyFilter = study,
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
            val initialPrefs = prefsRepo.prefsFlow.first()
            quizConfigFlow.value = QuizConfigState(
                selectedSubjects = initialPrefs.lastQuizSubjects,
                selectedDifficulties = initialPrefs.lastQuizDifficulties,
                selectedQtypes = initialPrefs.lastQuizQtypes,
                questionCount = initialPrefs.lastQuizQuestionCount,
                repeatAnsweredQuestions = false
            )
            reviseFilterFlow.value = ReviseFilterState(
                statusFilter = ReviseStatusFilter.entries.firstOrNull { it.name == initialPrefs.reviseStatusFilter }
                    ?: ReviseStatusFilter.ALL,
                selectedSubject = initialPrefs.reviseSubject,
                selectedDifficulty = initialPrefs.reviseDifficulty,
                selectedQtype = initialPrefs.reviseQtype,
                sortOrder = ReviseSortOrder.entries.firstOrNull { it.name == initialPrefs.reviseSortOrder }
                    ?: ReviseSortOrder.LAST_ATTEMPTED
            )
            studyFilterFlow.value = StudyFilterState(
                selectedSubject = initialPrefs.studySubject,
                selectedDifficulty = initialPrefs.studyDifficulty,
                selectedQtype = initialPrefs.studyQtype
            )
            isLoadedFlow.value = true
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
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val next = cfg.selectedSubjects.toMutableSet()
            if (next.contains(subject)) {
                if (next.size > 1) next.remove(subject)
            } else {
                next.add(subject)
            }
            updated = next
            cfg.copy(selectedSubjects = next)
        }
        updated?.let { nextSubjects ->
            viewModelScope.launch {
                prefsRepo.setLastQuizSubjects(nextSubjects)
            }
        }
    }

    fun toggleAllSubjects() {
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val all = CatapultConstants.ALL_SUBJECTS.toSet()
            val next = if (cfg.selectedSubjects.size == all.size) {
                setOf("Pharmacology")
            } else {
                all
            }
            updated = next
            cfg.copy(selectedSubjects = next)
        }
        updated?.let { nextSubjects ->
            viewModelScope.launch {
                prefsRepo.setLastQuizSubjects(nextSubjects)
            }
        }
    }

    fun toggleDifficulty(difficulty: String) {
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val next = cfg.selectedDifficulties.toMutableSet()
            if (next.contains(difficulty)) {
                if (next.size > 1) next.remove(difficulty)
            } else {
                next.add(difficulty)
            }
            updated = next
            cfg.copy(selectedDifficulties = next)
        }
        updated?.let { nextDiffs ->
            viewModelScope.launch {
                prefsRepo.setLastQuizDifficulties(nextDiffs)
            }
        }
    }

    fun toggleAllDifficulties() {
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val all = CatapultConstants.DIFFICULTIES.toSet()
            val next = if (cfg.selectedDifficulties.size == all.size) {
                setOf(CatapultConstants.DEFAULT_DIFFICULTY)
            } else {
                all
            }
            updated = next
            cfg.copy(selectedDifficulties = next)
        }
        updated?.let { nextDiffs ->
            viewModelScope.launch {
                prefsRepo.setLastQuizDifficulties(nextDiffs)
            }
        }
    }

    fun toggleQuestionType(qtype: String) {
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val next = cfg.selectedQtypes.toMutableSet()
            if (next.contains(qtype)) {
                if (next.size > 1) next.remove(qtype)
            } else {
                next.add(qtype)
            }
            updated = next
            cfg.copy(selectedQtypes = next)
        }
        updated?.let { nextQtypes ->
            viewModelScope.launch {
                prefsRepo.setLastQuizQtypes(nextQtypes)
            }
        }
    }

    fun toggleAllQuestionTypes() {
        var updated: Set<String>? = null
        quizConfigFlow.update { cfg ->
            val all = CatapultConstants.QUESTION_TYPES.toSet()
            val next = if (cfg.selectedQtypes.size == all.size) {
                setOf(CatapultConstants.DEFAULT_QTYPE)
            } else {
                all
            }
            updated = next
            cfg.copy(selectedQtypes = next)
        }
        updated?.let { nextQtypes ->
            viewModelScope.launch {
                prefsRepo.setLastQuizQtypes(nextQtypes)
            }
        }
    }

    fun setQuestionCount(count: Int) {
        val clamped = count.coerceIn(1, 100)
        if (quizConfigFlow.value.questionCount == clamped) return
        quizConfigFlow.update { it.copy(questionCount = clamped) }
        viewModelScope.launch {
            prefsRepo.setLastQuizQuestionCount(clamped)
        }
    }

    fun setRepeatAnsweredQuestions(repeat: Boolean) {
        quizConfigFlow.update { it.copy(repeatAnsweredQuestions = repeat) }
    }

    // Revise Solved filters
    fun setReviseStatusFilter(status: ReviseStatusFilter) {
        if (reviseFilterFlow.value.statusFilter == status) return
        reviseFilterFlow.update { it.copy(statusFilter = status) }
        viewModelScope.launch {
            prefsRepo.setReviseStatusFilter(status.name)
        }
    }

    fun setReviseSubject(subject: String) {
        if (reviseFilterFlow.value.selectedSubject == subject) return
        reviseFilterFlow.update { it.copy(selectedSubject = subject) }
        viewModelScope.launch {
            prefsRepo.setReviseSubject(subject)
        }
    }

    fun setReviseDifficulty(difficulty: String) {
        if (reviseFilterFlow.value.selectedDifficulty == difficulty) return
        reviseFilterFlow.update { it.copy(selectedDifficulty = difficulty) }
        viewModelScope.launch {
            prefsRepo.setReviseDifficulty(difficulty)
        }
    }

    fun setReviseQtype(qtype: String) {
        if (reviseFilterFlow.value.selectedQtype == qtype) return
        reviseFilterFlow.update { it.copy(selectedQtype = qtype) }
        viewModelScope.launch {
            prefsRepo.setReviseQtype(qtype)
        }
    }

    fun setReviseSortOrder(sortOrder: ReviseSortOrder) {
        if (reviseFilterFlow.value.sortOrder == sortOrder) return
        reviseFilterFlow.update { it.copy(sortOrder = sortOrder) }
        viewModelScope.launch {
            prefsRepo.setReviseSortOrder(sortOrder.name)
        }
    }

    // Study Unsolved filters
    fun setStudySubject(subject: String) {
        if (studyFilterFlow.value.selectedSubject == subject) return
        studyFilterFlow.update { it.copy(selectedSubject = subject) }
        viewModelScope.launch {
            prefsRepo.setStudySubject(subject)
        }
    }

    fun setStudyDifficulty(difficulty: String) {
        if (studyFilterFlow.value.selectedDifficulty == difficulty) return
        studyFilterFlow.update { it.copy(selectedDifficulty = difficulty) }
        viewModelScope.launch {
            prefsRepo.setStudyDifficulty(difficulty)
        }
    }

    fun setStudyQtype(qtype: String) {
        if (studyFilterFlow.value.selectedQtype == qtype) return
        studyFilterFlow.update { it.copy(selectedQtype = qtype) }
        viewModelScope.launch {
            prefsRepo.setStudyQtype(qtype)
        }
    }

    fun startQuizSession(): Boolean {
        val allQuestions = uiState.value.questions
        if (allQuestions.isEmpty()) return false

        val cfg = quizConfigFlow.value
        viewModelScope.launch {
            prefsRepo.setLastQuizSelections(
                subjects = cfg.selectedSubjects,
                difficulties = cfg.selectedDifficulties,
                qtypes = cfg.selectedQtypes,
                questionCount = cfg.questionCount
            )
        }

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
            val diffOk = cfg.selectedDifficulties.isEmpty() || cfg.selectedDifficulties.contains(q.difficulty)
            val typeOk = cfg.selectedQtypes.isEmpty() || cfg.selectedQtypes.contains(q.qtype)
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
