package com.example.data.seed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.QuestionEntity
import com.example.ui.theme.SubjectComputer
import com.example.ui.theme.SubjectEnglish
import com.example.ui.theme.SubjectMath
import com.example.ui.theme.SubjectScience
import com.example.ui.theme.SubjectSocial

enum class QuizMode {
    PRACTICE, // Immediate feedback & explanation after each answer
    EXAM      // Timed board-paper mode; feedback shown after submission
}

data class SubjectInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val subtitle: String,
    val chapters: List<String>,
    val icon: ImageVector,
    val accent: Color
)

data class PastPaperSet(
    val year: Int,
    val label: String,
    val examType: String,
    val durationMinutes: Int,
    val questions: List<QuestionEntity>,
    val subjectId: String? = null
)

data class QuizLaunchConfig(
    val title: String,
    val subtitle: String,
    val subjectId: String,
    val sourceType: String, // "SYLLABUS", "PAST_PAPER", "MIXED", "BOOKMARKS"
    val paperYear: Int? = null,
    val mode: QuizMode,
    val durationSeconds: Int,
    val questions: List<QuestionEntity>
)

data class SubjectMastery(
    val subject: SubjectInfo,
    val totalQuestions: Int,
    val syllabusCount: Int,
    val pastPaperCount: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val accuracyPercent: Int
)

object SslcCatalog {
    const val SUBJECT_MATH = "math"
    const val SUBJECT_SCIENCE = "science"
    const val SUBJECT_SOCIAL = "social"
    const val SUBJECT_ENGLISH = "english"
    const val SUBJECT_COMPUTER = "computer"

    val BOARD_OPTIONS = listOf(
        "SSLC State Board",
        "Kerala SSLC (SCERT)",
        "Karnataka SSLC (KSEAB)",
        "Tamil Nadu SSLC",
        "General Class 10"
    )

    val subjects = listOf(
        SubjectInfo(
            id = SUBJECT_MATH,
            name = "Mathematics",
            shortName = "Math",
            subtitle = "Algebra, Trigonometry & Geometry",
            chapters = listOf("Arithmetic Progressions", "Quadratic Equations", "Trigonometry", "Circles & Triangles", "Statistics & Probability"),
            icon = Icons.Rounded.Calculate,
            accent = SubjectMath
        ),
        SubjectInfo(
            id = SUBJECT_SCIENCE,
            name = "Science",
            shortName = "Science",
            subtitle = "Physics, Chemistry & Biology",
            chapters = listOf("Light & Optics", "Electricity", "Acids, Bases & Salts", "Chemical Reactions", "Life Processes & Heredity"),
            icon = Icons.Rounded.Biotech,
            accent = SubjectScience
        ),
        SubjectInfo(
            id = SUBJECT_SOCIAL,
            name = "Social Science",
            shortName = "Social",
            subtitle = "History, Geography, Civics & Economics",
            chapters = listOf("Nationalism in India", "Resources & Agriculture", "Constitution & Democracy", "Money & Credit"),
            icon = Icons.Rounded.Public,
            accent = SubjectSocial
        ),
        SubjectInfo(
            id = SUBJECT_ENGLISH,
            name = "English",
            shortName = "English",
            subtitle = "Grammar, Voice, Speech & Usage",
            chapters = listOf("Tenses & Agreement", "Active & Passive Voice", "Reported Speech", "Vocabulary & Clauses"),
            icon = Icons.Rounded.MenuBook,
            accent = SubjectEnglish
        ),
        SubjectInfo(
            id = SUBJECT_COMPUTER,
            name = "Computer / IT",
            shortName = "IT",
            subtitle = "Web, DBMS, Logic & Networking",
            chapters = listOf("HTML & Web Design", "Database Basics", "Computer Networks", "Algorithms & Logic"),
            icon = Icons.Rounded.Computer,
            accent = SubjectComputer
        )
    )

    val availableYears = listOf(2024, 2023, 2022, 2021, 2020, 2019)

    fun subjectById(id: String): SubjectInfo? = subjects.firstOrNull { it.id == id }
    fun subjectName(id: String): String = when (id) {
        "mixed" -> "Full Mock Exam"
        "bookmarks" -> "Saved Questions"
        else -> subjectById(id)?.name ?: "General"
    }
}
