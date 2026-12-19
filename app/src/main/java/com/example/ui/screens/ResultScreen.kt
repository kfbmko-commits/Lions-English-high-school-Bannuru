package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuestionEntity
import com.example.ui.state.QuizResultState

private enum class ReviewFilter(val label: String) {
    ALL("All"),
    CORRECT("Correct"),
    WRONG("Wrong"),
    SKIPPED("Skipped")
}

@Composable
fun ResultScreen(
    result: QuizResultState,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onRetake: () -> Unit,
    onBackHome: () -> Unit
) {
    BackHandler { onBackHome() }

    val colors = MaterialTheme.colorScheme
    val attempt = result.attempt
    val accuracy = attempt.accuracyPercent
    val grade = when {
        accuracy >= 90 -> "A+"
        accuracy >= 80 -> "A"
        accuracy >= 70 -> "B+"
        accuracy >= 60 -> "B"
        accuracy >= 50 -> "C+"
        else -> "Keep Going"
    }

    var filter by remember { mutableStateOf(ReviewFilter.ALL) }
    val indexedQuestions = result.config.questions.mapIndexed { idx, q -> idx to q }
    val filteredList = indexedQuestions.filter { (_, q) ->
        val picked = result.selectedAnswers[q.id]
        when (filter) {
            ReviewFilter.ALL -> true
            ReviewFilter.CORRECT -> picked == q.correctIndex
            ReviewFilter.WRONG -> picked != null && picked != q.correctIndex
            ReviewFilter.SKIPPED -> picked == null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Trophy Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_quiz_complete),
                            contentDescription = "Quiz completed trophy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(112.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (accuracy >= 60) colors.tertiaryContainer else colors.secondaryContainer
                        ) {
                            Text(
                                text = "Grade: $grade",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (accuracy >= 60) colors.onTertiaryContainer else colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        Text(
                            text = "$accuracy%",
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.primary
                        )

                        Text(
                            text = result.config.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResultStatPill(
                                label = "Correct",
                                value = "${attempt.correctCount}",
                                color = colors.tertiary,
                                container = colors.tertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            ResultStatPill(
                                label = "Wrong",
                                value = "${attempt.wrongCount}",
                                color = colors.error,
                                container = colors.errorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            ResultStatPill(
                                label = "Skipped",
                                value = "${attempt.skippedCount}",
                                color = colors.onSurfaceVariant,
                                container = colors.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Time taken: ${formatDuration(attempt.durationSeconds)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRetake,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("result_retake_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retake")
                            }
                            Button(
                                onClick = onBackHome,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("result_home_button")
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Done")
                            }
                        }
                    }
                }
            }

            // Answer Key Review Header
            item {
                Text(
                    text = "Answer Key & Explanations",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onBackground
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(ReviewFilter.entries) { _, item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            itemsIndexed(filteredList, key = { _, pair -> pair.second.id }) { _, (origIndex, question) ->
                val picked = result.selectedAnswers[question.id]
                ReviewQuestionCard(
                    number = origIndex + 1,
                    question = question,
                    pickedIndex = picked,
                    isBookmarked = bookmarkedIds.contains(question.id),
                    onToggleBookmark = { onToggleBookmark(question.id) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ResultStatPill(
    label: String,
    value: String,
    color: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun ReviewQuestionCard(
    number: Int,
    question: QuestionEntity,
    pickedIndex: Int?,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isCorrect = pickedIndex == question.correctIndex
    val isSkipped = pickedIndex == null

    val statusIcon = when {
        isCorrect -> Icons.Rounded.CheckCircle
        isSkipped -> Icons.Rounded.RemoveCircleOutline
        else -> Icons.Rounded.Cancel
    }
    val statusColor = when {
        isCorrect -> colors.tertiary
        isSkipped -> colors.onSurfaceVariant
        else -> colors.error
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Q$number • ${question.paperLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Save question",
                        tint = if (isBookmarked) colors.secondary else colors.onSurfaceVariant
                    )
                }
            }

            Text(
                text = question.prompt,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )

            if (!isSkipped && pickedIndex != null && !isCorrect) {
                Text(
                    text = "Your answer: ${'A' + pickedIndex}. ${question.options[pickedIndex]}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }

            Text(
                text = "Correct answer: ${'A' + question.correctIndex}. ${question.options[question.correctIndex]}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.tertiary
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = question.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
