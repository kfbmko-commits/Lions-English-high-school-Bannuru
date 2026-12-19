package com.example.data.repository

import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.QuestionDao
import com.example.data.local.QuestionEntity
import com.example.data.local.QuizAttemptDao
import com.example.data.local.QuizAttemptEntity
import com.example.data.seed.SslcQuestionBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class QuizRepository(
    private val questionDao: QuestionDao,
    private val attemptDao: QuizAttemptDao,
    private val bookmarkDao: BookmarkDao
) {
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (questionDao.countQuestions() < SslcQuestionBank.allQuestions.size) {
            questionDao.insertAll(SslcQuestionBank.allQuestions)
        }
    }

    fun observeAllQuestions(): Flow<List<QuestionEntity>> = questionDao.observeAllQuestions()

    fun observePastPaperQuestions(): Flow<List<QuestionEntity>> = questionDao.observePastPaperQuestions()

    fun observeAttempts(userId: Long): Flow<List<QuizAttemptEntity>> =
        attemptDao.observeAttemptsForUser(userId)

    fun observeBookmarkedIds(userId: Long): Flow<Set<String>> =
        bookmarkDao.observeBookmarkedIds(userId).map { it.toSet() }

    fun observeBookmarkedQuestions(userId: Long): Flow<List<QuestionEntity>> =
        bookmarkDao.observeBookmarkedQuestions(userId)

    suspend fun toggleBookmark(userId: Long, questionId: String, currentlyBookmarked: Boolean) =
        withContext(Dispatchers.IO) {
            if (currentlyBookmarked) {
                bookmarkDao.deleteBookmark(userId, questionId)
            } else {
                bookmarkDao.insertBookmark(BookmarkEntity(userId = userId, questionId = questionId))
            }
        }

    suspend fun getSyllabusQuestions(subjectId: String): List<QuestionEntity> =
        withContext(Dispatchers.IO) {
            questionDao.getSyllabusBySubject(subjectId)
        }

    suspend fun getAllSubjectQuestions(subjectId: String): List<QuestionEntity> =
        withContext(Dispatchers.IO) {
            questionDao.getBySubject(subjectId)
        }

    suspend fun getPastPaperQuestions(year: Int, subjectId: String? = null): List<QuestionEntity> =
        withContext(Dispatchers.IO) {
            questionDao.getByPaperYear(year, subjectId)
        }

    suspend fun getRandomMockExam(limit: Int = 15): List<QuestionEntity> =
        withContext(Dispatchers.IO) {
            questionDao.getAllOnce().shuffled().take(limit)
        }

    suspend fun saveAttempt(
        userId: Long,
        title: String,
        subjectId: String,
        sourceType: String,
        paperYear: Int?,
        questions: List<QuestionEntity>,
        selectedAnswers: Map<String, Int>,
        durationSeconds: Int
    ): QuizAttemptEntity = withContext(Dispatchers.IO) {
        var correct = 0
        var wrong = 0
        var skipped = 0
        val serialized = questions.joinToString(";") { q ->
            val picked = selectedAnswers[q.id]
            when {
                picked == null -> skipped++
                picked == q.correctIndex -> correct++
                else -> wrong++
            }
            "${q.id}=${picked ?: -1}"
        }

        val attempt = QuizAttemptEntity(
            userId = userId,
            title = title,
            subjectId = subjectId,
            sourceType = sourceType,
            paperYear = paperYear,
            totalQuestions = questions.size,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            durationSeconds = durationSeconds,
            responsesSerialized = serialized
        )
        val id = attemptDao.insertAttempt(attempt)
        attempt.copy(id = id)
    }

    suspend fun clearHistory(userId: Long) = withContext(Dispatchers.IO) {
        attemptDao.clearForUser(userId)
    }

    companion object {
        fun parseResponses(serialized: String): Map<String, Int> {
            if (serialized.isBlank()) return emptyMap()
            return buildMap {
                serialized.split(";").forEach { pair ->
                    val parts = pair.split("=")
                    if (parts.size == 2) {
                        val value = parts[1].toIntOrNull()
                        if (value != null && value >= 0) {
                            put(parts[0], value)
                        }
                    }
                }
            }
        }
    }
}
