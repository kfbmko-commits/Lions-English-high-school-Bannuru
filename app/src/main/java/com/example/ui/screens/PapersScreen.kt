package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.seed.PastPaperSet
import com.example.data.seed.SslcCatalog
import com.example.ui.state.StudyOverviewState

@Composable
fun PapersScreen(
    overview: StudyOverviewState,
    selectedYear: Int?,
    selectedSubjectId: String?,
    onSelectYear: (Int?) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onStartPaper: (PastPaperSet) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    // Filter full board paper sets by year and subject
    val filteredSets = overview.pastPaperSets
        .filter { set -> selectedYear == null || set.year == selectedYear }
        .mapNotNull { set ->
            if (selectedSubjectId == null) {
                set
            } else {
                val filteredQs = set.questions.filter { it.subjectId == selectedSubjectId }
                if (filteredQs.isEmpty()) null else set.copy(
                    questions = filteredQs,
                    subjectId = selectedSubjectId,
                    durationMinutes = (filteredQs.size * 2).coerceAtLeast(4)
                )
            }
        }

    // Combined subject past paper archive when subject is selected
    val subjectPastPaperQuestions = if (selectedSubjectId != null) {
        overview.allQuestions.filter {
            it.sourceType == "PAST_PAPER" &&
                it.subjectId == selectedSubjectId &&
                (selectedYear == null || it.paperYear == selectedYear)
        }
    } else emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Old Question Papers",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onBackground
                    )
                    Text(
                        text = "Timed board exam papers & solved keys",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.secondaryContainer
                ) {
                    Text(
                        text = "2019–2024",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Year Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Filter by Exam Year",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedYear == null,
                            onClick = { onSelectYear(null) },
                            label = { Text("All Years") },
                            modifier = Modifier.testTag("paper_year_all")
                        )
                    }
                    items(SslcCatalog.availableYears) { year ->
                        FilterChip(
                            selected = selectedYear == year,
                            onClick = { onSelectYear(if (selectedYear == year) null else year) },
                            label = { Text(year.toString()) },
                            modifier = Modifier.testTag("paper_year_$year")
                        )
                    }
                }
            }
        }

        // Subject Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Filter by Subject",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSubjectId == null,
                            onClick = { onSelectSubject(null) },
                            label = { Text("All Subjects") }
                        )
                    }
                    items(SslcCatalog.subjects) { subject ->
                        FilterChip(
                            selected = selectedSubjectId == subject.id,
                            onClick = {
                                onSelectSubject(if (selectedSubjectId == subject.id) null else subject.id)
                            },
                            label = { Text(subject.shortName) }
                        )
                    }
                }
            }
        }

        // Subject-specific compiled archive card when a subject filter is active
        if (selectedSubjectId != null && subjectPastPaperQuestions.isNotEmpty()) {
            val subject = SslcCatalog.subjectById(selectedSubjectId)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All ${subject?.name.orEmpty()} Past Paper Qs",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onPrimaryContainer
                            )
                            Text(
                                text = "${subjectPastPaperQuestions.size} questions combined across years",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onStartPaper(
                                    PastPaperSet(
                                        year = selectedYear ?: 2024,
                                        label = "${subject?.shortName ?: "Subject"} Past Papers",
                                        examType = "Compiled Board Archive",
                                        durationMinutes = (subjectPastPaperQuestions.size * 2).coerceAtLeast(6),
                                        questions = subjectPastPaperQuestions,
                                        subjectId = selectedSubjectId
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Start")
                        }
                    }
                }
            }
        }

        if (filteredSets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterListOff,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No matching question papers",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Try clearing the year or subject filter to see all archived board papers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onSelectYear(null)
                                onSelectSubject(null)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredSets, key = { "${it.year}_${it.subjectId ?: "all"}" }) { paper ->
                val bestScore = if (paper.subjectId == null) overview.bestScoreByYear[paper.year] else null
                PastPaperCard(
                    paper = paper,
                    bestScore = bestScore,
                    onStart = { onStartPaper(paper) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun PastPaperCard(
    paper: PastPaperSet,
    bestScore: Int?,
    onStart: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val subjectLabel = paper.subjectId?.let { SslcCatalog.subjectName(it) } ?: "All 5 Subjects"
    val totalMarks = paper.questions.sumOf { it.marks }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paper_card_${paper.year}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = paper.year.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = paper.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "${paper.examType} • $subjectLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (bestScore != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$bestScore%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PaperMetaItem(icon = Icons.Rounded.Description, text = "${paper.questions.size} Qs")
                PaperMetaItem(icon = Icons.Rounded.Schedule, text = "${paper.durationMinutes} min")
                PaperMetaItem(icon = Icons.Rounded.Star, text = "$totalMarks marks")
            }

            Button(
                onClick = onStart,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_paper_${paper.year}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Timed Paper", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PaperMetaItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
    }
}
