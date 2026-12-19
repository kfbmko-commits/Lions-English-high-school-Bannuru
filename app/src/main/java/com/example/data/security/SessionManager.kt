package com.example.data.security

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Stores only the non-sensitive active local user ID and display theme preference.
 * Passwords and hashes are never written to SharedPreferences.
 */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeUserId = MutableStateFlow(readUserId())
    val activeUserId: StateFlow<Long?> = _activeUserId.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private fun readUserId(): Long? {
        val id = prefs.getLong(KEY_ACTIVE_USER_ID, NO_USER)
        return if (id > 0L) id else null
    }

    private fun readThemeMode(): ThemeMode {
        val stored = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
    }

    fun setActiveUser(userId: Long) {
        prefs.edit { putLong(KEY_ACTIVE_USER_ID, userId) }
        _activeUserId.value = userId
    }

    fun clearSession() {
        prefs.edit { remove(KEY_ACTIVE_USER_ID) }
        _activeUserId.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
        _themeMode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "sslc_quiz_session"
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val NO_USER = -1L
    }
}
