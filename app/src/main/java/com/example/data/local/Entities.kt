package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val email: String,
    val boardName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["subjectId"]),
        Index(value = ["sourceType"]),
        Index(value = ["paperYear"])
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val chapter: String,
    val sourceType: String, // "SYLLABUS" or "PAST_PAPER"
    val paperYear: Int? = null,
    val paperLabel: String, // e.g., "March 2024 Board" or "Ch. 3 • Quadratics"
    val difficulty: String, // "Easy", "Medium", "Hard"
    val marks: Int = 1,
    val prompt: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int, // 0..3
    val explanation: String
) {
    val options: List<String>
        get() = listOf(optionA, optionB, optionC, optionD)
}

@Entity(
    tableName = "quiz_attempts",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["completedAt"])
    ]
)
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val subjectId: String,
    val sourceType: String, // "SYLLABUS", "PAST_PAPER", "MIXED", "BOOKMARKS"
    val paperYear: Int? = null,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val durationSeconds: Int,
    val completedAt: Long = System.currentTimeMillis(),
    val responsesSerialized: String // "qId=selectedIndex;qId2=selectedIndex2"
) {
    val accuracyPercent: Int
        get() = if (totalQuestions == 0) 0 else ((correctCount * 100f) / totalQuestions).toInt()
}

@Entity(
    tableName = "bookmarks",
    primaryKeys = ["userId", "questionId"],
    indices = [Index(value = ["userId"])]
)
data class BookmarkEntity(
    val userId: Long,
    val questionId: String,
    val createdAt: Long = System.currentTimeMillis()
)
