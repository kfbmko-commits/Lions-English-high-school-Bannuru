package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.seed.QuizMode
import com.example.data.seed.SslcCatalog
import com.example.ui.state.ActiveQuizState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    state: ActiveQuizState,
    bookmarkedIds: Set<String>,
    onSelectAnswer: (questionId: String, optionIndex: Int) -> Unit,
    onToggleBookmark: (questionId: String) -> Unit,
    onJumpToQuestion: (index: Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showExitConfirm by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showPalette by remember { mutableStateOf(false) }

    BackHandler {
        showExitConfirm = true
    }

    val question = state.currentQuestion ?: return
    val total = state.config.questions.size
    val selectedOption = state.selectedAnswers[question.id]
    val isRevealed = state.config.mode == QuizMode.PRACTICE && state.revealedQuestionIds.contains(question.id)
    val isBookmarked = bookmarkedIds.contains(question.id)
    val subject = SslcCatalog.subjectById(question.subjectId)

    val timerSeconds = if (state.config.mode == QuizMode.EXAM) state.remainingSeconds else state.elapsedSeconds
    val isLowTime = state.config.mode == QuizMode.EXAM && state.remainingSeconds <= 60
    val formattedTime = formatDuration(timerSeconds)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Quiz Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showExitConfirm = true },
                    modifier = Modifier.testTag("quiz_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit quiz",
                        tint = colors.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.config.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = if (state.config.mode == QuizMode.EXAM) "Timed Exam Mode" else "Practice Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isLowTime) colors.errorContainer else colors.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Timer",
                            tint = if (isLowTime) colors.onErrorContainer else colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isLowTime) colors.onErrorContainer else colors.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = { showPalette = true },
                    modifier = Modifier.testTag("quiz_palette_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Question palette",
                        tint = colors.primary
                    )
                }
            }

            // Progress Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Question ${state.currentIndex + 1} of $total",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                    Text(
                        text = "${state.answeredCount}/$total answered",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { ((state.currentIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                    color = colors.primary,
                    trackColor = colors.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            // Question Scroll Area
            AnimatedContent(
                targetState = question,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "question_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { currentQ ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Question Card
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = (subject?.accent ?: colors.primary).copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = currentQ.paperLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = subject?.accent ?: colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.surfaceVariant
                                        ) {
                                            Text(
                                                text = "${currentQ.marks}m",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleBookmark(currentQ.id) },
                                        modifier = Modifier.testTag("quiz_bookmark_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) {
                                                Icons.Rounded.Bookmark
                                            } else {
                                                Icons.Rounded.BookmarkBorder
                                            },
                                            contentDescription = if (isBookmarked) "Remove bookmark" else "Save question",
                                            tint = if (isBookmarked) colors.secondary else colors.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = currentQ.prompt,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.onSurface
                                )
                            }
                        }

                        // Options
                        currentQ.options.forEachIndexed { idx, optionText ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == currentQ.correctIndex

                            val containerColor: Color
                            val borderColor: Color
                            val badgeColor: Color
                            val badgeTextColor: Color
                            val trailingIcon: androidx.compose.ui.graphics.vector.ImageVector?
                            val trailingTint: Color

                            when {
                                isRevealed && isCorrect -> {
                                    containerColor = colors.tertiaryContainer
                                    borderColor = colors.tertiary
                                    badgeColor = colors.tertiary
                                    badgeTextColor = Color.White
                                    trailingIcon = Icons.Rounded.CheckCircle
                                    trailingTint = colors.tertiary
                                }
                                isRevealed && isSelected && !isCorrect -> {
                                    containerColor = colors.errorContainer
                                    borderColor = colors.error
                                    badgeColor = colors.error
                                    badgeTextColor = Color.White
                                    trailingIcon = Icons.Rounded.Cancel
                                    trailingTint = colors.error
                                }
                                isSelected -> {
                                    containerColor = colors.primaryContainer
                                    borderColor = colors.primary
                                    badgeColor = colors.primary
                                    badgeTextColor = colors.onPrimary
                                    trailingIcon = null
                                    trailingTint = Color.Transparent
                                }
                                else -> {
                                    containerColor = colors.surface
                                    borderColor = colors.outlineVariant
                                    badgeColor = colors.surfaceVariant
                                    badgeTextColor = colors.onSurfaceVariant
                                    trailingIcon = null
                                    trailingTint = Color.Transparent
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = containerColor,
                                border = BorderStroke(if (isSelected || (isRevealed && isCorrect)) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectAnswer(currentQ.id, idx) }
                                    .testTag("quiz_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ('A' + idx).toString(),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = badgeTextColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (trailingIcon != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = trailingIcon,
                                            contentDescription = null,
                                            tint = trailingTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Practice Mode Explanation Box
                        AnimatedVisibility(visible = isRevealed) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selectedOption == currentQ.correctIndex) {
                                    colors.tertiaryContainer
                                } else {
                                    colors.secondaryContainer
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = if (selectedOption == currentQ.correctIndex) {
                                            colors.onTertiaryContainer
                                        } else {
                                            colors.onSecondaryContainer
                                        },
                                        modifier = Modifier
                                            .size(20.dp)
                                            .padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (selectedOption == currentQ.correctIndex) {
                                                "Correct! Here's why:"
                                            } else {
                                                "Correct answer is ${'A' + currentQ.correctIndex}"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selectedOption == currentQ.correctIndex) {
                                                colors.onTertiaryContainer
                                            } else {
                                                colors.onSecondaryContainer
                                            }
                                        )
                                        Text(
                                            text = currentQ.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selectedOption == currentQ.correctIndex) {
                                                colors.onTertiaryContainer
                                            } else {
                                                colors.onSecondaryContainer
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar
            Surface(
                color = colors.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrevious,
                        enabled = state.currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("quiz_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous question",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prev")
                    }

                    if (!state.isLastQuestion && state.config.mode == QuizMode.EXAM) {
                        TextButton(
                            onClick = { showSubmitConfirm = true },
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Finish")
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(0.01f))
                    }

                    Button(
                        onClick = {
                            if (state.isLastQuestion) {
                                showSubmitConfirm = true
                            } else {
                                onNext()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isLastQuestion) colors.tertiary else colors.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text(
                            text = if (state.isLastQuestion) "Submit Quiz" else "Next Question",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (state.isLastQuestion) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Question Palette Sheet
    if (showPalette) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPalette = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Question Palette (${state.answeredCount}/$total answered)",
                    style = MaterialTheme.typography.titleMedium
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(state.config.questions) { idx, q ->
                        val isCurrent = idx == state.currentIndex
                        val answered = state.selectedAnswers.containsKey(q.id)
                        Surface(
                            onClick = {
                                onJumpToQuestion(idx)
                                showPalette = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCurrent -> colors.primary
                                answered -> colors.tertiaryContainer
                                else -> colors.surfaceVariant
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isCurrent -> colors.onPrimary
                                        answered -> colors.onTertiaryContainer
                                        else -> colors.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        showPalette = false
                        showSubmitConfirm = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Submit Quiz")
                }
            }
        }
    }

    if (showSubmitConfirm) {
        val unanswered = total - state.answeredCount
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Quiz?") },
            text = {
                Text(
                    if (unanswered > 0) {
                        "You still have $unanswered unanswered question(s). Do you want to submit now?"
                    } else {
                        "All $total questions answered. Ready to view your score and answer key?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmit()
                    },
                    modifier = Modifier.testTag("confirm_submit_quiz")
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) {
                    Text("Keep Reviewing")
                }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave quiz?") },
            text = { Text("Your current quiz progress won't be saved unless you submit.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text("Leave")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Continue")
                }
            }
        )
    }
}

fun formatDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
