package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:identifier) OR (email != '' AND LOWER(email) = LOWER(:identifier)) LIMIT 1")
    suspend fun findByIdentifier(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("UPDATE users SET passwordHash = :hash, passwordSalt = :salt WHERE id = :userId")
    suspend fun updatePassword(userId: Long, hash: String, salt: String)

    @Query("UPDATE users SET fullName = :fullName, boardName = :boardName WHERE id = :userId")
    suspend fun updateProfile(userId: Long, fullName: String, boardName: String)
}

@Dao
interface QuestionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun countQuestions(): Int

    @Query("SELECT * FROM questions ORDER BY subjectId, sourceType, paperYear DESC, id")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY sourceType, paperYear DESC, id")
    suspend fun getBySubject(subjectId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE sourceType = 'PAST_PAPER' ORDER BY paperYear DESC, subjectId, id")
    fun observePastPaperQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE paperYear = :year AND (:subjectId IS NULL OR subjectId = :subjectId) ORDER BY subjectId, id")
    suspend fun getByPaperYear(year: Int, subjectId: String?): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE sourceType = 'SYLLABUS' AND subjectId = :subjectId ORDER BY chapter, id")
    suspend fun getSyllabusBySubject(subjectId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId AND sourceType = :sourceType")
    suspend fun getBySubjectAndSource(subjectId: String, sourceType: String): List<QuestionEntity>

    @Query("SELECT * FROM questions")
    suspend fun getAllOnce(): List<QuestionEntity>
}

@Dao
interface QuizAttemptDao {
    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("SELECT * FROM quiz_attempts WHERE userId = :userId ORDER BY completedAt DESC")
    fun observeAttemptsForUser(userId: Long): Flow<List<QuizAttemptEntity>>

    @Query("DELETE FROM quiz_attempts WHERE userId = :userId")
    suspend fun clearForUser(userId: Long)
}

@Dao
interface BookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE userId = :userId AND questionId = :questionId")
    suspend fun deleteBookmark(userId: Long, questionId: String)

    @Query("SELECT questionId FROM bookmarks WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeBookmarkedIds(userId: Long): Flow<List<String>>

    @Query(
        """
        SELECT q.* FROM questions q
        INNER JOIN bookmarks b ON q.id = b.questionId
        WHERE b.userId = :userId
        ORDER BY b.createdAt DESC
        """
    )
    fun observeBookmarkedQuestions(userId: Long): Flow<List<QuestionEntity>>
}
