package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Examination
import com.example.data.model.Goal
import com.example.data.model.Habit
import com.example.data.model.HorizonProgressSnapshot
import com.example.data.model.Milestone
import com.example.data.model.ProgressHorizon
import com.example.data.model.SessionRecord
import com.example.data.model.TaskItem
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceMode
import com.example.domain.DateKeys
import com.example.domain.GoalProgressEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LifeCaptureCard
import com.example.ui.components.Progress3DCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TaskRowCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.CaptureUiState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    profile: UserProfile?,
    snapshot: HorizonProgressSnapshot,
    selectedHorizon: ProgressHorizon,
    onSelectHorizon: (ProgressHorizon) -> Unit,
    captureState: CaptureUiState,
    onCaptureSubmit: (String, Bitmap?) -> Unit,
    onOpenCapturePreview: () -> Unit,
    onNotice: (String) -> Unit,
    onSetWorkspace: (WorkspaceMode) -> Unit,
    tasks: List<TaskItem>,
    goals: List<Goal>,
    milestones: List<Milestone>,
    habits: List<Habit>,
    exams: List<Examination>,
    sessions: List<SessionRecord>,
    onToggleTask: (TaskItem) -> Unit,
    onToggleHabit: (Habit) -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenStudy: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val today = DateKeys.today()
    val dateLabel = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault()))
    }
    val greeting = remember(profile?.displayName) {
        val hour = LocalTime.now().hour
        val part = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        val first = profile?.displayName?.substringBefore(" ").orEmpty().ifBlank { "there" }
        "$part, $first"
    }
    val mode = WorkspaceMode.safeValueOf(profile?.workspaceMode)
    val enabledWidgets = remember(profile?.dashboardWidgets) {
        (profile?.dashboardWidgets ?: "PRIORITY,SESSIONS,HABITS,EXAMS,MILESTONES,FOCUS,SUGGESTION")
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    val pendingToday = tasks.filter { !it.completed && (it.dueDate == today || it.dueDate.isBlank()) }
        .sortedBy { when (it.priority) { "HIGH" -> 0; "MEDIUM" -> 1; else -> 2 } }
    val todaySessions = sessions.filter { it.sessionDate == today }
    val upcomingExam = exams
        .mapNotNull { e -> DateKeys.daysUntil(e.examDate)?.takeIf { it >= 0 }?.let { e to it } }
        .minByOrNull { it.second }
    val nextMilestone = milestones.firstOrNull { !it.completed }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Workspace Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenCopilot)
                                .testTag("home_copilot_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "Open AI Copilot",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Copilot", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = mode == WorkspaceMode.STUDY,
                            onClick = { onSetWorkspace(WorkspaceMode.STUDY) },
                            label = { Text("Study Mode") },
                            leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("workspace_study_chip")
                        )
                        FilterChip(
                            selected = mode == WorkspaceMode.LIFE,
                            onClick = { onSetWorkspace(WorkspaceMode.LIFE) },
                            label = { Text("Life Mode") },
                            leadingIcon = { Icon(Icons.Rounded.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("workspace_life_chip")
                        )
                        Spacer(Modifier.weight(1f))
                        Surface(
                            color = glass.gold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "LVL ${snapshot.level}",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 1. HERO: 3D Animated Multi-Horizon Progress Visualization
            item {
                Progress3DCard(
                    snapshot = snapshot,
                    selectedHorizon = selectedHorizon,
                    onSelectHorizon = onSelectHorizon,
                    reducedMotion = profile?.reducedMotion ?: false
                )
            }

            // 2. FLAGSHIP: LIFE CAPTURE — Your AI Planning Inbox (Directly Underneath!)
            item {
                LifeCaptureCard(
                    captureState = captureState,
                    onSubmit = onCaptureSubmit,
                    onRetryPreview = onOpenCapturePreview,
                    onNotice = onNotice
                )
            }

            // 3. Customizable Widget Deck
            enabledWidgets.forEach { widgetKey ->
                when (widgetKey) {
                    "PRIORITY" -> item(key = "w_priority") {
                        SectionHeader(
                            title = "Up Next",
                            subtitle = "${pendingToday.size} pending today",
                            actionLabel = "Planner",
                            onAction = onOpenPlanner
                        )
                        Spacer(Modifier.height(6.dp))
                        if (pendingToday.isEmpty()) {
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = glass.emerald)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Clear runway! Write in Life Capture above to plan your next step.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.mutedText
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                pendingToday.take(3).forEach { task ->
                                    TaskRowCard(task = task, onToggle = { onToggleTask(task) })
                                }
                            }
                        }
                    }

                    "FOCUS" -> item(key = "w_focus") {
                        GlassCard(onClick = onOpenFocus) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Quick Focus Session", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${todaySessions.sumOf { it.durationMinutes }} min recorded today • Pomodoro & Ambient",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.mutedText
                                    )
                                }
                                Button(onClick = onOpenFocus, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }

                    "HABITS" -> if (habits.isNotEmpty()) {
                        item(key = "w_habits") {
                            GlassCard {
                                SectionHeader("Habits & Consistency", "${habits.count { today in it.completedDatesSet() }}/${habits.size} done today")
                                Spacer(Modifier.height(6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    habits.take(3).forEach { habit ->
                                        val done = today in habit.completedDatesSet()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                                .clickable { onToggleHabit(habit) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = if (done) glass.gold else glass.mutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(habit.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            Text(
                                                text = if (done) "Done" else "${habit.streakCount}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (done) glass.emerald else glass.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "EXAMS" -> if (upcomingExam != null) {
                        item(key = "w_exams") {
                            val (exam, days) = upcomingExam
                            GlassCard(onClick = onOpenStudy) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = glass.coral)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exam.title, style = MaterialTheme.typography.titleMedium)
                                        Text("Due ${DateKeys.formatShort(exam.examDate)}", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                    }
                                    Text(
                                        text = if (days == 0L) "TODAY" else "${days}d left",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.coral
                                    )
                                }
                            }
                        }
                    }

                    "MILESTONES" -> if (nextMilestone != null) {
                        item(key = "w_milestone") {
                            val prog = GoalProgressEngine.milestoneProgress(nextMilestone, tasks)
                            GlassCard(onClick = onOpenGoals) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = glass.gold)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Next Milestone", style = MaterialTheme.typography.labelSmall, color = glass.gold)
                                        Text(nextMilestone.title, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text("+${nextMilestone.xpReward} XP", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }

                    "SUGGESTION" -> item(key = "w_suggestion") {
                        GlassCard(onClick = onOpenCopilot) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Daily AI Guidance", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = if (goals.isEmpty()) "Start small: type one study or life goal in Life Capture and I'll shape it into milestones."
                                        else "Tap Copilot to review your ${pendingToday.size} open task(s) or ask in English, Hindi, or Hinglish.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
