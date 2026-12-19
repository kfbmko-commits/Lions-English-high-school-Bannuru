package com.example

import com.example.data.repository.QuizRepository
import com.example.data.security.PasswordHasher
import com.example.data.seed.SslcCatalog
import com.example.data.seed.SslcQuestionBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SslcQuizCoreTest {

    @Test
    fun passwordHasher_verifiesCorrectAndRejectsWrongPassword() {
        val hashed = PasswordHasher.hashPassword("Study@2026".toCharArray())
        assertTrue(PasswordHasher.verifyPassword("Study@2026".toCharArray(), hashed.hash, hashed.salt))
        assertFalse(PasswordHasher.verifyPassword("WrongPass!".toCharArray(), hashed.hash, hashed.salt))

        val hashedAgain = PasswordHasher.hashPassword("Study@2026".toCharArray())
        assertNotEquals("Each password hash should use a fresh salt", hashed.salt, hashedAgain.salt)
    }

    @Test
    fun questionBank_hasUniqueIdsAndValidOptionsAcrossSubjects() {
        val questions = SslcQuestionBank.allQuestions
        assertTrue("Expected at least 50 questions", questions.size >= 50)
        assertEquals("All question IDs must be unique", questions.size, questions.map { it.id }.distinct().size)

        questions.forEach { q ->
            assertTrue("correctIndex out of bounds for ${q.id}", q.correctIndex in 0..3)
            assertTrue("explanation blank for ${q.id}", q.explanation.isNotBlank())
            assertTrue("prompt blank for ${q.id}", q.prompt.isNotBlank())
        }

        SslcCatalog.subjects.forEach { subject ->
            val subQs = questions.filter { it.subjectId == subject.id }
            assertTrue("Missing syllabus questions for ${subject.name}", subQs.any { it.sourceType == "SYLLABUS" })
            assertTrue("Missing past paper questions for ${subject.name}", subQs.any { it.sourceType == "PAST_PAPER" })
        }
    }

    @Test
    fun parseResponses_skipsUnansweredAndParsesSelections() {
        val parsed = QuizRepository.parseResponses("q1=2;q2=-1;q3=0")
        assertEquals(mapOf("q1" to 2, "q3" to 0), parsed)
    }
}
