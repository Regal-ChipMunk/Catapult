package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.CatapultViewModel
import com.example.ui.screens.AnswerResultScreen
import com.example.ui.screens.CreateQuestionScreen
import com.example.ui.screens.FinalScoreSummaryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuestionScreen
import com.example.ui.screens.ReviseSolvedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StartQuizScreen
import com.example.ui.screens.StudyUnsolvedScreen
import com.example.ui.theme.CatapultTheme
import com.example.ui.theme.LightPrimary

object CatapultRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CREATE_QUESTION = "create_question"
    const val START_QUIZ = "start_quiz"
    const val QUESTION = "question"
    const val ANSWER_RESULT = "answer_result"
    const val SCORE_SUMMARY = "score_summary"
    const val REVISE_SOLVED = "revise_solved"
    const val STUDY_UNSOLVED = "study_unsolved"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CatapultViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = uiState.prefs.isDarkMode

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            CatapultTheme(darkTheme = isDark) {
                if (!uiState.isLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LightPrimary)
                    )
                } else {
                    CatapultAppNavHost(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun CatapultAppNavHost(viewModel: CatapultViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val startDest = if (uiState.prefs.seenSplash) CatapultRoutes.HOME else CatapultRoutes.SPLASH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        NavHost(
            navController = navController,
            startDestination = startDest
        ) {
            composable(CatapultRoutes.SPLASH) {
                SplashScreen(
                    onGetStarted = {
                        viewModel.markSplashSeen()
                        navController.navigate(CatapultRoutes.HOME) {
                            popUpTo(CatapultRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(CatapultRoutes.HOME) {
                HomeScreen(
                    stats = uiState.homeStats,
                    isDarkMode = uiState.prefs.isDarkMode,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onOpenSettings = {
                        viewModel.clearStatusBanners()
                        navController.navigate(CatapultRoutes.SETTINGS)
                    },
                    onAddCustomQuestion = {
                        navController.navigate(CatapultRoutes.CREATE_QUESTION)
                    },
                    onOpenRevise = {
                        navController.navigate(CatapultRoutes.REVISE_SOLVED)
                    },
                    onOpenStudy = {
                        navController.navigate(CatapultRoutes.STUDY_UNSOLVED)
                    },
                    onStartPractice = {
                        navController.navigate(CatapultRoutes.START_QUIZ)
                    }
                )
            }

            composable(CatapultRoutes.CREATE_QUESTION) {
                val maxNum = uiState.questions.maxOfOrNull { it.questionNumber } ?: 0
                val nextNum = maxOf(uiState.prefs.nextQuestionNumber, maxNum + 1, 1)
                CreateQuestionScreen(
                    initialQuestionNumber = nextNum,
                    initialSubject = uiState.prefs.lastAuthorSubject,
                    initialDifficulty = uiState.prefs.lastAuthorDifficulty,
                    initialQtype = uiState.prefs.lastAuthorQtype,
                    onSubjectChanged = viewModel::updateAuthorSubject,
                    onDifficultyChanged = viewModel::updateAuthorDifficulty,
                    onQtypeChanged = viewModel::updateAuthorQtype,
                    onCopyImageFromUri = viewModel::copyImageToStorage,
                    onDeleteLocalImage = viewModel::deleteLocalImage,
                    onSaveQuestion = viewModel::saveCustomQuestion,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(CatapultRoutes.START_QUIZ) {
                StartQuizScreen(
                    config = uiState.quizConfig,
                    totalBankCount = uiState.questions.size,
                    unansweredCount = uiState.homeStats.unsolvedCount,
                    onToggleSubject = viewModel::toggleSubject,
                    onToggleAllSubjects = viewModel::toggleAllSubjects,
                    onToggleDifficulty = viewModel::toggleDifficulty,
                    onToggleAllDifficulties = viewModel::toggleAllDifficulties,
                    onToggleQtype = viewModel::toggleQuestionType,
                    onToggleAllQtypes = viewModel::toggleAllQuestionTypes,
                    onChangeCount = viewModel::setQuestionCount,
                    onToggleRepeatAnswered = viewModel::setRepeatAnsweredQuestions,
                    onStartQuiz = {
                        if (viewModel.startQuizSession()) {
                            navController.navigate(CatapultRoutes.QUESTION)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(CatapultRoutes.QUESTION) {
                QuestionScreen(
                    session = uiState.quizSession,
                    onSelectOption = viewModel::selectOption,
                    onSubmitAnswer = {
                        viewModel.submitAnswer(forceTimeUp = false, onSubmitted = {})
                    },
                    onCloseQuiz = {
                        viewModel.abortQuizSession()
                        navController.popBackStack(CatapultRoutes.HOME, inclusive = false)
                    },
                    onNavigateToResult = {
                        navController.navigate(CatapultRoutes.ANSWER_RESULT) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAuthor = {
                        viewModel.abortQuizSession()
                        navController.navigate(CatapultRoutes.CREATE_QUESTION) {
                            popUpTo(CatapultRoutes.HOME) { inclusive = false }
                        }
                    }
                )
            }

            composable(CatapultRoutes.ANSWER_RESULT) {
                AnswerResultScreen(
                    activeResult = uiState.quizSession.activeResult,
                    onNextOrFinish = {
                        val hasNext = viewModel.advanceFromAnswerResult()
                        if (hasNext) {
                            navController.popBackStack(CatapultRoutes.QUESTION, inclusive = false)
                        } else {
                            navController.navigate(CatapultRoutes.SCORE_SUMMARY) {
                                popUpTo(CatapultRoutes.HOME) { inclusive = false }
                            }
                        }
                    },
                    onCloseQuiz = {
                        viewModel.abortQuizSession()
                        navController.popBackStack(CatapultRoutes.HOME, inclusive = false)
                    },
                    onNavigateToAuthor = {
                        viewModel.abortQuizSession()
                        navController.navigate(CatapultRoutes.CREATE_QUESTION) {
                            popUpTo(CatapultRoutes.HOME) { inclusive = false }
                        }
                    }
                )
            }

            composable(CatapultRoutes.SCORE_SUMMARY) {
                FinalScoreSummaryScreen(
                    session = uiState.quizSession,
                    onBackToHome = {
                        viewModel.finishAndCommitSession()
                        navController.popBackStack(CatapultRoutes.HOME, inclusive = false)
                    }
                )
            }

            composable(CatapultRoutes.REVISE_SOLVED) {
                ReviseSolvedScreen(
                    allQuestions = uiState.questions,
                    filterState = uiState.reviseFilter,
                    onStatusFilterChanged = viewModel::setReviseStatusFilter,
                    onSubjectChanged = viewModel::setReviseSubject,
                    onDifficultyChanged = viewModel::setReviseDifficulty,
                    onQtypeChanged = viewModel::setReviseQtype,
                    onSortOrderChanged = viewModel::setReviseSortOrder,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(CatapultRoutes.STUDY_UNSOLVED) {
                StudyUnsolvedScreen(
                    allQuestions = uiState.questions,
                    filterState = uiState.studyFilter,
                    onSubjectChanged = viewModel::setStudySubject,
                    onDifficultyChanged = viewModel::setStudyDifficulty,
                    onQtypeChanged = viewModel::setStudyQtype,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(CatapultRoutes.SETTINGS) {
                SettingsScreen(
                    prefs = uiState.prefs,
                    dataStatusMessage = uiState.dataStatusMessage,
                    clearStatusMessage = uiState.clearStatusMessage,
                    onSetDarkMode = viewModel::setDarkMode,
                    onSetDailyGoal = viewModel::setDailyGoal,
                    onSetTimerSeconds = viewModel::setTimerSeconds,
                    onImportZip = viewModel::importZip,
                    onExportZip = viewModel::exportZip,
                    onClearAllData = viewModel::clearAllData,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
