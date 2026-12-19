package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.QuizRepository
import com.example.data.security.SessionManager
import com.example.data.security.ThemeMode
import com.example.ui.SslcQuizApp
import com.example.ui.state.AuthViewModel
import com.example.ui.theme.SslcQuizTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val sessionManager = SessionManager(applicationContext)
        val authRepository = AuthRepository(db.userDao(), sessionManager)
        val quizRepository = QuizRepository(db.questionDao(), db.quizAttemptDao(), db.bookmarkDao())

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(authRepository)
            )
            val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            SslcQuizTheme(darkTheme = darkTheme) {
                SslcQuizApp(
                    authViewModel = authViewModel,
                    quizRepository = quizRepository
                )
            }
        }
    }
}
