package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.QuestionEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.repository.QuizRepository
import com.example.data.seed.PastPaperSet
import com.example.data.seed.QuizLaunchConfig
import com.example.data.seed.QuizMode
import com.example.data.seed.SslcCatalog
import com.example.data.seed.SubjectMastery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab { HOME, PAPERS, SAVED, PROFILE }

sealed interface AppScreenRoute {
    data object MainTabs : AppScreenRoute
    data object Quiz : AppScreenRoute
    data object Result : AppScreenRoute
}

data class ActiveQuizState(
    val config: QuizLaunchConfig,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val revealedQuestionIds: Set<String> = emptySet(),
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int = config.durationSeconds,
    val isSubmitting: Boolean = false
) {
    val currentQuestion: QuestionEntity?
        get() = config.questions.getOrNull(currentIndex)

    val answeredCount: Int
        get() = selectedAnswers.size

    val isLastQuestion: Boolean
        get() = currentIndex >= config.questions.lastIndex
}

data class QuizResultState(
    val attempt: QuizAttemptEntity,
    val config: QuizLaunchConfig,
    val selectedAnswers: Map<String, Int>
)

data class StudyOverviewState(
    val isSeeded: Boolean = false,
    val allQuestions: List<QuestionEntity> = emptyList(),
    val attempts: List<QuizAttemptEntity> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val bookmarkedQuestions: List<QuestionEntity> = emptyList(),
    val subjectMasteries: List<SubjectMastery> = emptyList(),
    val pastPaperSets: List<PastPaperSet> = emptyList(),
    val totalQuizzesTaken: Int = 0,
    val totalQuestionsAnswered: Int = 0,
    val overallAccuracy: Int = 0,
    val streakDays: Int = 0,
    val bestScoreByYear: Map<Int, Int> = emptyMap()
)

class MainViewModel(
    private val userId: Long,
    private val quizRepository: QuizRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _route = MutableStateFlow<AppScreenRoute>(AppScreenRoute.MainTabs)
    val route: StateFlow<AppScreenRoute> = _route.asStateFlow()

    private val _selectedPaperYear = MutableStateFlow<Int?>(null)
    val selectedPaperYear: StateFlow<Int?> = _selectedPaperYear.asStateFlow()

    private val _selectedPaperSubject = MutableStateFlow<String?>(null)
    val selectedPaperSubject: StateFlow<String?> = _selectedPaperSubject.asStateFlow()

    private val _selectedSavedSubject = MutableStateFlow<String?>(null)
    val selectedSavedSubject: StateFlow<String?> = _selectedSavedSubject.asStateFlow()

    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()

    private val _quizResult = MutableStateFlow<QuizResultState?>(null)
    val quizResult: StateFlow<QuizResultState?> = _quizResult.asStateFlow()

    private var timerJob: Job? = null

    private val _seeded = MutableStateFlow(false)

    val overviewState: StateFlow<StudyOverviewState> = combine(
        _seeded,
        quizRepository.observeAllQuestions(),
        quizRepository.observeAttempts(userId),
        quizRepository.observeBookmarkedIds(userId),
        quizRepository.observeBookmarkedQuestions(userId)
    ) { seeded, questions, attempts, bookmarkedIds, bookmarkedQuestions ->
        buildOverview(seeded, questions, attempts, bookmarkedIds, bookmarkedQuestions)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyOverviewState()
    )

    init {
        viewModelScope.launch {
            quizRepository.ensureSeeded()
            _seeded.value = true
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (_route.value != AppScreenRoute.MainTabs) {
            stopTimer()
            _route.value = AppScreenRoute.MainTabs
        }
    }

    fun setPaperYearFilter(year: Int?) {
        _selectedPaperYear.value = year
    }

    fun setPaperSubjectFilter(subjectId: String?) {
        _selectedPaperSubject.value = subjectId
    }

    fun setSavedSubjectFilter(subjectId: String?) {
        _selectedSavedSubject.value = subjectId
    }

    fun startSubjectQuiz(subjectId: String, syllabusOnly: Boolean = false) {
        val subject = SslcCatalog.subjectById(subjectId) ?: return
        viewModelScope.launch {
            val questions = if (syllabusOnly) {
                quizRepository.getSyllabusQuestions(subjectId)
            } else {
                quizRepository.getAllSubjectQuestions(subjectId)
            }
            if (questions.isEmpty()) return@launch
            val config = QuizLaunchConfig(
                title = if (syllabusOnly) "${subject.name} Syllabus" else "${subject.name} Practice",
                subtitle = if (syllabusOnly) "Chapter-wise core concepts" else "Syllabus + past board questions",
                subjectId = subjectId,
                sourceType = if (syllabusOnly) "SYLLABUS" else "MIXED",
                paperYear = null,
                mode = QuizMode.PRACTICE,
                durationSeconds = questions.size * 60,
                questions = questions
            )
            launchQuiz(config)
        }
    }

    fun startPastPaperSet(paper: PastPaperSet) {
        if (paper.questions.isEmpty()) return
        val subjectName = paper.subjectId?.let { SslcCatalog.subjectName(it) } ?: "All Subjects"
        val config = QuizLaunchConfig(
            title = "${paper.label}",
            subtitle = "$subjectName • ${paper.examType}",
            subjectId = paper.subjectId ?: "mixed",
            sourceType = "PAST_PAPER",
            paperYear = paper.year,
            mode = QuizMode.EXAM,
            durationSeconds = paper.durationMinutes * 60,
            questions = paper.questions
        )
        launchQuiz(config)
    }

    fun startQuickMockExam(questionCount: Int = 10) {
        viewModelScope.launch {
            val questions = quizRepository.getRandomMockExam(questionCount)
            if (questions.isEmpty()) return@launch
            val config = QuizLaunchConfig(
                title = "Daily SSLC Mock",
                subtitle = "Mixed syllabus & past board paper",
                subjectId = "mixed",
                sourceType = "MIXED",
                paperYear = null,
                mode = QuizMode.EXAM,
                durationSeconds = questions.size * 60,
                questions = questions
            )
            launchQuiz(config)
        }
    }

    fun startSavedQuestionsQuiz(questions: List<QuestionEntity>) {
        if (questions.isEmpty()) return
        val config = QuizLaunchConfig(
            title = "Saved Questions Review",
            subtitle = "Bookmarked for revision",
            subjectId = "bookmarks",
            sourceType = "BOOKMARKS",
            paperYear = null,
            mode = QuizMode.PRACTICE,
            durationSeconds = questions.size * 60,
            questions = questions
        )
        launchQuiz(config)
    }

    fun retakeCurrentResult() {
        val current = _quizResult.value ?: return
        launchQuiz(current.config)
    }

    private fun launchQuiz(config: QuizLaunchConfig) {
        stopTimer()
        _quizResult.value = null
        _activeQuiz.value = ActiveQuizState(config = config)
        _route.value = AppScreenRoute.Quiz
        startTimer(config.mode)
    }

    private fun startTimer(mode: QuizMode) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeQuiz.value ?: break
                if (current.isSubmitting) break
                val newElapsed = current.elapsedSeconds + 1
                val newRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                _activeQuiz.value = current.copy(
                    elapsedSeconds = newElapsed,
                    remainingSeconds = newRemaining
                )
                if (mode == QuizMode.EXAM && newRemaining == 0) {
                    submitQuiz()
                    break
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun selectAnswer(questionId: String, optionIndex: Int) {
        _activeQuiz.update { state ->
            if (state == null || state.isSubmitting) return@update state
            // In Practice mode, once revealed, lock answer for honest feedback
            if (state.config.mode == QuizMode.PRACTICE && state.revealedQuestionIds.contains(questionId)) {
                return@update state
            }
            val updatedAnswers = state.selectedAnswers + (questionId to optionIndex)
            val updatedRevealed = if (state.config.mode == QuizMode.PRACTICE) {
                state.revealedQuestionIds + questionId
            } else {
                state.revealedQuestionIds
            }
            state.copy(
                selectedAnswers = updatedAnswers,
                revealedQuestionIds = updatedRevealed
            )
        }
    }

    fun goToQuestion(index: Int) {
        _activeQuiz.update { state ->
            if (state == null) return@update null
            val safe = index.coerceIn(0, state.config.questions.lastIndex)
            state.copy(currentIndex = safe)
        }
    }

    fun nextQuestion() {
        val state = _activeQuiz.value ?: return
        if (state.isLastQuestion) {
            submitQuiz()
        } else {
            goToQuestion(state.currentIndex + 1)
        }
    }

    fun previousQuestion() {
        val state = _activeQuiz.value ?: return
        if (state.currentIndex > 0) {
            goToQuestion(state.currentIndex - 1)
        }
    }

    fun submitQuiz() {
        val state = _activeQuiz.value ?: return
        if (state.isSubmitting) return
        stopTimer()
        _activeQuiz.update { it?.copy(isSubmitting = true) }

        viewModelScope.launch {
            val saved = quizRepository.saveAttempt(
                userId = userId,
                title = state.config.title,
                subjectId = state.config.subjectId,
                sourceType = state.config.sourceType,
                paperYear = state.config.paperYear,
                questions = state.config.questions,
                selectedAnswers = state.selectedAnswers,
                durationSeconds = state.elapsedSeconds.coerceAtLeast(1)
            )
            _quizResult.value = QuizResultState(
                attempt = saved,
                config = state.config,
                selectedAnswers = state.selectedAnswers
            )
            _activeQuiz.value = null
            _route.value = AppScreenRoute.Result
        }
    }

    fun exitQuizToHome() {
        stopTimer()
        _activeQuiz.value = null
        _route.value = AppScreenRoute.MainTabs
    }

    fun toggleBookmark(questionId: String) {
        val currentlyBookmarked = overviewState.value.bookmarkedIds.contains(questionId)
        viewModelScope.launch {
            quizRepository.toggleBookmark(userId, questionId, currentlyBookmarked)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            quizRepository.clearHistory(userId)
        }
    }

    fun openAttemptReview(attempt: QuizAttemptEntity) {
        val allQuestions = overviewState.value.allQuestions
        val responses = QuizRepository.parseResponses(attempt.responsesSerialized)
        val questionIds = attempt.responsesSerialized
            .split(";")
            .mapNotNull { it.substringBefore("=", "").takeIf { id -> id.isNotBlank() } }
        val questionMap = allQuestions.associateBy { it.id }
        val orderedQuestions = questionIds.mapNotNull { questionMap[it] }
        if (orderedQuestions.isEmpty()) return

        val config = QuizLaunchConfig(
            title = attempt.title,
            subtitle = "Past attempt review",
            subjectId = attempt.subjectId,
            sourceType = attempt.sourceType,
            paperYear = attempt.paperYear,
            mode = if (attempt.sourceType == "PAST_PAPER") QuizMode.EXAM else QuizMode.PRACTICE,
            durationSeconds = attempt.durationSeconds.coerceAtLeast(60),
            questions = orderedQuestions
        )
        _quizResult.value = QuizResultState(
            attempt = attempt,
            config = config,
            selectedAnswers = responses
        )
        _route.value = AppScreenRoute.Result
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }

    private fun buildOverview(
        seeded: Boolean,
        questions: List<QuestionEntity>,
        attempts: List<QuizAttemptEntity>,
        bookmarkedIds: Set<String>,
        bookmarkedQuestions: List<QuestionEntity>
    ): StudyOverviewState {
        val questionMap = questions.associateBy { it.id }
        val attemptedBySubject = mutableMapOf<String, MutableSet<String>>()
        val correctBySubject = mutableMapOf<String, MutableSet<String>>()

        attempts.forEach { attempt ->
            val responses = QuizRepository.parseResponses(attempt.responsesSerialized)
            responses.forEach { (qId, picked) ->
                val q = questionMap[qId] ?: return@forEach
                attemptedBySubject.getOrPut(q.subjectId) { mutableSetOf() }.add(qId)
                if (picked == q.correctIndex) {
                    correctBySubject.getOrPut(q.subjectId) { mutableSetOf() }.add(qId)
                }
            }
        }

        val masteries = SslcCatalog.subjects.map { subject ->
            val subjectQs = questions.filter { it.subjectId == subject.id }
            val sylCount = subjectQs.count { it.sourceType == "SYLLABUS" }
            val ppCount = subjectQs.count { it.sourceType == "PAST_PAPER" }
            val attempted = attemptedBySubject[subject.id]?.size ?: 0
            val correct = correctBySubject[subject.id]?.size ?: 0
            val accuracy = if (attempted == 0) 0 else ((correct * 100f) / attempted).toInt()
            SubjectMastery(
                subject = subject,
                totalQuestions = subjectQs.size,
                syllabusCount = sylCount,
                pastPaperCount = ppCount,
                attemptedCount = attempted,
                correctCount = correct,
                accuracyPercent = accuracy
            )
        }

        val pastPaperQuestions = questions.filter { it.sourceType == "PAST_PAPER" && it.paperYear != null }
        val groupedByYear = pastPaperQuestions.groupBy { it.paperYear!! }
        val paperSets = groupedByYear.keys.sortedDescending().map { year ->
            val qs = groupedByYear[year].orEmpty().sortedBy { it.subjectId }
            val examLabel = when (year) {
                2021 -> "2021 Model Paper"
                else -> "March $year Board"
            }
            PastPaperSet(
                year = year,
                label = examLabel,
                examType = if (year == 2021) "Official Model Paper" else "SSLC Board Paper",
                durationMinutes = (qs.size * 1.5f).toInt().coerceAtLeast(8),
                questions = qs
            )
        }

        val totalAnswered = attempts.sumOf { it.correctCount + it.wrongCount }
        val totalCorrect = attempts.sumOf { it.correctCount }
        val overallAcc = if (totalAnswered == 0) 0 else ((totalCorrect * 100f) / totalAnswered).toInt()

        val bestByYear = mutableMapOf<Int, Int>()
        attempts.filter { it.paperYear != null }.forEach { attempt ->
            val y = attempt.paperYear!!
            val prev = bestByYear[y] ?: -1
            if (attempt.accuracyPercent > prev) {
                bestByYear[y] = attempt.accuracyPercent
            }
        }

        return StudyOverviewState(
            isSeeded = seeded,
            allQuestions = questions,
            attempts = attempts,
            bookmarkedIds = bookmarkedIds,
            bookmarkedQuestions = bookmarkedQuestions,
            subjectMasteries = masteries,
            pastPaperSets = paperSets,
            totalQuizzesTaken = attempts.size,
            totalQuestionsAnswered = totalAnswered,
            overallAccuracy = overallAcc,
            streakDays = computeStreakDays(attempts),
            bestScoreByYear = bestByYear
        )
    }

    private fun computeStreakDays(attempts: List<QuizAttemptEntity>): Int {
        if (attempts.isEmpty()) return 0
        val days = attempts.map { timestampToDayKey(it.completedAt) }.distinct().sortedDescending()
        val today = timestampToDayKey(System.currentTimeMillis())
        val yesterday = today - 1
        if (days.first() < yesterday) return 0

        var streak = 1
        for (i in 0 until days.lastIndex) {
            if (days[i] - days[i + 1] == 1) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    private fun timestampToDayKey(timeMs: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timeMs
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return year * 366 + dayOfYear
    }

    class Factory(
        private val userId: Long,
        private val quizRepository: QuizRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(userId, quizRepository) as T
        }
    }
}
