package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.local.UserEntity
import com.example.data.repository.QuizRepository
import com.example.data.security.ThemeMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PapersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.state.AppScreenRoute
import com.example.ui.state.AuthViewModel
import com.example.ui.state.MainTab
import com.example.ui.state.MainViewModel

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(
        tab = MainTab.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavDestination(
        tab = MainTab.PAPERS,
        labelRes = R.string.nav_papers,
        selectedIcon = Icons.Rounded.Description,
        unselectedIcon = Icons.Outlined.Description,
        testTag = "nav_papers"
    ),
    NavDestination(
        tab = MainTab.SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved"
    ),
    NavDestination(
        tab = MainTab.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
)

@Composable
fun SslcQuizApp(
    authViewModel: AuthViewModel,
    quizRepository: QuizRepository
) {
    val activeUser by authViewModel.activeUser.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (!authUiState.initialized) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val user = activeUser
            if (user == null) {
                AuthScreen(
                    uiState = authUiState,
                    onSelectTab = authViewModel::selectTab,
                    onIdentifierChanged = authViewModel::onIdentifierChanged,
                    onFullNameChanged = authViewModel::onFullNameChanged,
                    onUsernameChanged = authViewModel::onUsernameChanged,
                    onEmailChanged = authViewModel::onEmailChanged,
                    onBoardChanged = authViewModel::onBoardChanged,
                    onPasswordChanged = authViewModel::onPasswordChanged,
                    onConfirmPasswordChanged = authViewModel::onConfirmPasswordChanged,
                    onTogglePasswordVisibility = authViewModel::togglePasswordVisibility,
                    onToggleConfirmPasswordVisibility = authViewModel::toggleConfirmPasswordVisibility,
                    onSubmitSignIn = authViewModel::submitSignIn,
                    onSubmitRegister = authViewModel::submitRegister
                )
            } else {
                key(user.id) {
                    val mainViewModel: MainViewModel = viewModel(
                        key = "user_${user.id}",
                        factory = MainViewModel.Factory(user.id, quizRepository)
                    )
                    AuthenticatedShell(
                        user = user,
                        viewModel = mainViewModel,
                        themeMode = themeMode,
                        onSetThemeMode = authViewModel::setThemeMode,
                        onChangePassword = { current, newPw, confirm, callback ->
                            authViewModel.changePassword(user.id, current, newPw, confirm, callback)
                        },
                        onUpdateProfile = { name, board, callback ->
                            authViewModel.updateProfile(user.id, name, board, callback)
                        },
                        onSignOut = authViewModel::signOut
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    user: UserEntity,
    viewModel: MainViewModel,
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit,
    onChangePassword: (String, String, String, (Boolean, String) -> Unit) -> Unit,
    onUpdateProfile: (String, String, (Boolean, String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val route by viewModel.route.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val overview by viewModel.overviewState.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val quizResult by viewModel.quizResult.collectAsStateWithLifecycle()
    val selectedPaperYear by viewModel.selectedPaperYear.collectAsStateWithLifecycle()
    val selectedPaperSubject by viewModel.selectedPaperSubject.collectAsStateWithLifecycle()
    val selectedSavedSubject by viewModel.selectedSavedSubject.collectAsStateWithLifecycle()

    Crossfade(targetState = route, label = "app_route_crossfade") { currentRoute ->
        when (currentRoute) {
            AppScreenRoute.Quiz -> {
                val quiz = activeQuiz
                if (quiz != null) {
                    QuizScreen(
                        state = quiz,
                        bookmarkedIds = overview.bookmarkedIds,
                        onSelectAnswer = viewModel::selectAnswer,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onJumpToQuestion = viewModel::goToQuestion,
                        onPrevious = viewModel::previousQuestion,
                        onNext = viewModel::nextQuestion,
                        onSubmit = viewModel::submitQuiz,
                        onExit = viewModel::exitQuizToHome
                    )
                }
            }

            AppScreenRoute.Result -> {
                val result = quizResult
                if (result != null) {
                    ResultScreen(
                        result = result,
                        bookmarkedIds = overview.bookmarkedIds,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onRetake = viewModel::retakeCurrentResult,
                        onBackHome = viewModel::exitQuizToHome
                    )
                }
            }

            AppScreenRoute.MainTabs -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 720.dp

                    val tabContent: @Composable (Modifier) -> Unit = { contentModifier ->
                        Box(
                            modifier = contentModifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 860.dp)
                            ) {
                                when (selectedTab) {
                                    MainTab.HOME -> HomeScreen(
                                        user = user,
                                        overview = overview,
                                        onStartQuickMock = { viewModel.startQuickMockExam(10) },
                                        onOpenPastPapers = { viewModel.selectTab(MainTab.PAPERS) },
                                        onStartSubjectQuiz = viewModel::startSubjectQuiz,
                                        onReviewAttempt = viewModel::openAttemptReview
                                    )

                                    MainTab.PAPERS -> PapersScreen(
                                        overview = overview,
                                        selectedYear = selectedPaperYear,
                                        selectedSubjectId = selectedPaperSubject,
                                        onSelectYear = viewModel::setPaperYearFilter,
                                        onSelectSubject = viewModel::setPaperSubjectFilter,
                                        onStartPaper = viewModel::startPastPaperSet
                                    )

                                    MainTab.SAVED -> SavedScreen(
                                        bookmarkedQuestions = overview.bookmarkedQuestions,
                                        selectedSubjectId = selectedSavedSubject,
                                        onSelectSubject = viewModel::setSavedSubjectFilter,
                                        onToggleBookmark = viewModel::toggleBookmark,
                                        onPracticeSaved = viewModel::startSavedQuestionsQuiz,
                                        onBrowseHome = { viewModel.selectTab(MainTab.HOME) }
                                    )

                                    MainTab.PROFILE -> ProfileScreen(
                                        user = user,
                                        overview = overview,
                                        themeMode = themeMode,
                                        onSetThemeMode = onSetThemeMode,
                                        onReviewAttempt = viewModel::openAttemptReview,
                                        onChangePassword = onChangePassword,
                                        onUpdateProfile = onUpdateProfile,
                                        onClearHistory = viewModel::clearHistory,
                                        onSignOut = onSignOut
                                    )
                                }
                            }
                        }
                    }

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                navDestinations.forEach { dest ->
                                    val selected = selectedTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                            tabContent(Modifier.weight(1f))
                        }
                    } else {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    navDestinations.forEach { dest ->
                                        val selected = selectedTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            tabContent(Modifier.padding(innerPadding))
                        }
                    }
                }
            }
        }
    }
}
