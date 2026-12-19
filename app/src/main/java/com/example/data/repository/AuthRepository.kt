package com.example.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.security.PasswordHasher
import com.example.data.security.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    val activeUser: Flow<UserEntity?> = sessionManager.activeUserId.flatMapLatest { userId ->
        if (userId == null) flowOf(null) else userDao.observeUserById(userId)
    }

    val themeMode = sessionManager.themeMode

    suspend fun hasExistingAccounts(): Boolean = withContext(Dispatchers.IO) {
        userDao.countUsers() > 0
    }

    suspend fun register(
        fullName: String,
        username: String,
        email: String,
        boardName: String,
        password: String,
        confirmPassword: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        val cleanEmail = email.trim().lowercase()

        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (!USERNAME_REGEX.matches(cleanUser)) {
            return@withContext Result.failure(
                IllegalArgumentException("Username must be 3–24 characters using letters, numbers, dots, or underscores.")
            )
        }
        if (cleanEmail.isNotEmpty() && !EMAIL_REGEX.matches(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address or leave it blank."))
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return@withContext Result.failure(
                IllegalArgumentException("Password must be at least $MIN_PASSWORD_LENGTH characters long.")
            )
        }
        if (password != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("Passwords do not match."))
        }

        val existing = userDao.findByIdentifier(cleanUser)
        if (existing != null) {
            return@withContext Result.failure(IllegalArgumentException("That username is already registered on this device."))
        }

        val chars = password.toCharArray()
        val hashed = try {
            PasswordHasher.hashPassword(chars)
        } finally {
            chars.fill('\u0000')
        }

        val user = UserEntity(
            fullName = cleanName,
            username = cleanUser,
            email = cleanEmail,
            boardName = boardName.ifBlank { "SSLC State Board" },
            passwordHash = hashed.hash,
            passwordSalt = hashed.salt
        )

        try {
            val id = userDao.insertUser(user)
            val created = user.copy(id = id)
            sessionManager.setActiveUser(id)
            Result.success(created)
        } catch (_: SQLiteConstraintException) {
            Result.failure(IllegalArgumentException("That username is already registered on this device."))
        }
    }

    suspend fun login(identifier: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isEmpty() || password.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter both username/email and password."))
        }

        val user = userDao.findByIdentifier(cleanId)
            ?: return@withContext Result.failure(IllegalArgumentException("No account found with that username or email."))

        val chars = password.toCharArray()
        val matches = try {
            PasswordHasher.verifyPassword(chars, user.passwordHash, user.passwordSalt)
        } finally {
            chars.fill('\u0000')
        }

        if (!matches) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }

        sessionManager.setActiveUser(user.id)
        Result.success(user)
    }

    suspend fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return@withContext Result.failure(
                IllegalArgumentException("New password must be at least $MIN_PASSWORD_LENGTH characters.")
            )
        }
        if (newPassword != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("New passwords do not match."))
        }

        val user = userDao.getUserById(userId)
            ?: return@withContext Result.failure(IllegalArgumentException("Account not found."))

        val currentChars = currentPassword.toCharArray()
        val verified = try {
            PasswordHasher.verifyPassword(currentChars, user.passwordHash, user.passwordSalt)
        } finally {
            currentChars.fill('\u0000')
        }
        if (!verified) {
            return@withContext Result.failure(IllegalArgumentException("Current password is incorrect."))
        }

        val newChars = newPassword.toCharArray()
        val hashed = try {
            PasswordHasher.hashPassword(newChars)
        } finally {
            newChars.fill('\u0000')
        }
        userDao.updatePassword(userId, hashed.hash, hashed.salt)
        Result.success(Unit)
    }

    suspend fun updateProfile(userId: Long, fullName: String, boardName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val clean = fullName.trim()
            if (clean.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
            }
            userDao.updateProfile(userId, clean, boardName.ifBlank { "SSLC State Board" })
            Result.success(Unit)
        }

    fun logout() {
        sessionManager.clearSession()
    }

    fun setThemeMode(mode: com.example.data.security.ThemeMode) {
        sessionManager.setThemeMode(mode)
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6
        private val USERNAME_REGEX = Regex("^[a-z0-9._]{3,24}$")
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
