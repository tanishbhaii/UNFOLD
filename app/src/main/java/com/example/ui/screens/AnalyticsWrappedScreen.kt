package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Goal
import com.example.data.model.GoalStatus
import com.example.data.model.Habit
import com.example.data.model.Milestone
import com.example.data.model.NoteItem
import com.example.data.model.SessionRecord
import com.example.data.model.TaskItem
import com.example.domain.DateKeys
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.AiStreamState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AnalyticsWrappedScreen(
    tasks: List<TaskItem>,
    goals: List<Goal>,
    milestones: List<Milestone>,
    chapters: List<Chapter>,
    habits: List<Habit>,
    sessions: List<SessionRecord>,
    notes: List<NoteItem>,
    weeklyReviewState: AiStreamState,
    onGenerateWeeklyReview: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val glass = LocalGlassTokens.current

    val weekStart = remember { DateKeys.startOfWeek() }
    val weekEnd = remember { DateKeys.endOfWeek() }
    val thisMonth = remember { LocalDate.now() }
    val monthLabel = remember {
        thisMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    val weekStats = remember(tasks, sessions, habits, chapters) {
        val weekTasks = tasks.filter {
            val d = DateKeys.parseOrNull(it.dueDate)
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }
        val weekDone = weekTasks.count { it.completed }
        val weekFocusMin = sessions.filter {
            val d = DateKeys.parseOrNull(it.sessionDate)
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }.sumOf { it.durationMinutes }

        var habitHits = 0
        val habitSlots = habits.size * 7
        habits.forEach { h ->
            val set = h.completedDatesSet()
            for (offset in 0..6) {
                if (set.contains(weekStart.plusDays(offset.toLong()).toString())) habitHits++
            }
        }
        val habitRate = if (habitSlots > 0) (habitHits * 100) / habitSlots else 0
        val completedChapters = chapters.count { ChapterStatus.safeValueOf(it.status) == ChapterStatus.COMPLETED }
        WeekStats(weekDone, weekTasks.size, weekFocusMin, habitRate, completedChapters, chapters.size)
    }

    val monthStats = remember(tasks, sessions, milestones, goals, notes) {
        val monthTasksDone = tasks.count {
            it.completed && DateKeys.parseOrNull(it.completedDate.ifBlank { it.dueDate })?.let { d ->
                d.year == thisMonth.year && d.month == thisMonth.month
            } == true
        }
        val monthFocusMin = sessions.filter {
            DateKeys.parseOrNull(it.sessionDate)?.let { d ->
                d.year == thisMonth.year && d.month == thisMonth.month
            } == true
        }.sumOf { it.durationMinutes }
        val monthMilestones = milestones.count {
            it.completed && DateKeys.parseOrNull(it.completedDate)?.let { d ->
                d.year == thisMonth.year && d.month == thisMonth.month
            } == true
        }
        val goalsAchieved = goals.count { GoalStatus.safeValueOf(it.status) == GoalStatus.COMPLETED }
        val monthNotes = notes.count {
            DateKeys.parseOrNull(it.noteDate)?.let { d ->
                d.year == thisMonth.year && d.month == thisMonth.month
            } == true
        }
        MonthWrapped(monthTasksDone, monthFocusMin, monthMilestones, goalsAchieved, monthNotes)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Analytics & Life Wrapped", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Strictly derived from your recorded activity",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "This Week", subtitle = "Live snapshot across tasks, focus, habits & syllabus")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Tasks Done",
                        value = "${weekStats.tasksDone}/${weekStats.tasksTotal}",
                        sub = if (weekStats.tasksTotal > 0) "${(weekStats.tasksDone * 100) / weekStats.tasksTotal}%" else "None planned",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Focus Time",
                        value = "${weekStats.focusMinutes}m",
                        sub = String.format(Locale.US, "%.1f hrs", weekStats.focusMinutes / 60f),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Habit Rhythm",
                        value = "${weekStats.habitRate}%",
                        sub = "Past 7 days",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Syllabus",
                        value = "${weekStats.chaptersDone}/${weekStats.chaptersTotal}",
                        sub = "Chapters completed",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                GlassCard {
                    Text("Task Completion Ratio", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val ratio = if (weekStats.tasksTotal > 0) {
                        weekStats.tasksDone.toFloat() / weekStats.tasksTotal.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = glass.emerald,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (weekStats.tasksTotal == 0) {
                            "No tasks scheduled in this week yet."
                        } else {
                            "${weekStats.tasksDone} of ${weekStats.tasksTotal} scheduled tasks completed this week."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.mutedText
                    )
                }
            }

            item {
                SectionHeader(
                    title = "AI Weekly Review",
                    subtitle = "Grounded reflection & next-week adjustments"
                )
                GlassCard {
                    Button(
                        onClick = onGenerateWeeklyReview,
                        enabled = weeklyReviewState !is AiStreamState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_weekly_review_btn")
                    ) {
                        if (weeklyReviewState is AiStreamState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Reviewing your week…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Weekly Review")
                        }
                    }

                    when (weeklyReviewState) {
                        is AiStreamState.Streaming -> {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = weeklyReviewState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiStreamState.Error -> {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = weeklyReviewState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        else -> Unit
                    }
                }
            }

            item {
                SectionHeader(
                    title = "My Life Wrapped",
                    subtitle = "Private monthly recap • never shared automatically"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, glass.barBorder, RoundedCornerShape(24.dp))
                        .testTag("life_wrapped_card")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wrapped_backdrop_1797841356829),
                        contentDescription = "My Life Wrapped background artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x990A0D14), Color(0xE60A0D14))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = monthLabel.uppercase(Locale.getDefault()),
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF22D3EE)
                                )
                                Text(
                                    text = "My Life Wrapped",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = Color(0x33FFFFFF),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Private", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }

                        if (monthStats.isEmpty()) {
                            Text(
                                text = "As you complete tasks, log focus sessions, write notes, and reach milestones this month, your real recap appears here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0)
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                WrappedStat("${monthStats.tasksDone}", "Tasks done", Modifier.weight(1f))
                                WrappedStat("${monthStats.focusMinutes}m", "Focused", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                WrappedStat("${monthStats.milestonesDone}", "Milestones", Modifier.weight(1f))
                                WrappedStat("${monthStats.goalsAchieved}", "Goals achieved", Modifier.weight(1f))
                            }
                            WrappedStat("${monthStats.notesSaved}", "Journal & notes captured", Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    val glass = LocalGlassTokens.current
    GlassCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = glass.mutedText)
        Spacer(Modifier.height(4.dp))
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun WrappedStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x26FFFFFF))
            .padding(12.dp)
    ) {
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBD5E1))
    }
}

private data class WeekStats(
    val tasksDone: Int,
    val tasksTotal: Int,
    val focusMinutes: Int,
    val habitRate: Int,
    val chaptersDone: Int,
    val chaptersTotal: Int
)

private data class MonthWrapped(
    val tasksDone: Int,
    val focusMinutes: Int,
    val milestonesDone: Int,
    val goalsAchieved: Int,
    val notesSaved: Int
) {
    fun isEmpty() = tasksDone == 0 && focusMinutes == 0 && milestonesDone == 0 && goalsAchieved == 0 && notesSaved == 0
}
