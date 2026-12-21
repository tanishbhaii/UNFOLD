package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Goal
import com.example.data.model.GoalHorizon
import com.example.data.model.GoalStatus
import com.example.data.model.Milestone
import com.example.data.model.TaskItem
import com.example.data.model.WorkspaceMode
import com.example.domain.DateKeys
import com.example.domain.GoalProgressEngine
import com.example.domain.XpRules
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GoalsScreen(
    goals: List<Goal>,
    milestones: List<Milestone>,
    tasks: List<TaskItem>,
    onSaveGoal: (Goal) -> Unit,
    onCompleteGoal: (Goal) -> Unit,
    onSaveMilestone: (Milestone) -> Unit,
    onToggleMilestone: (Milestone) -> Unit,
    onAiBreakdown: (Goal) -> Unit,
    onOpenAchievements: () -> Unit
) {
    val glass = LocalGlassTokens.current
    var viewMode by remember { mutableStateOf("Goals") } // Goals or Life Map
    var horizonFilter by remember { mutableStateOf("ALL") }
    var showCreateGoal by remember { mutableStateOf(false) }
    var addMilestoneForGoal by remember { mutableStateOf<Goal?>(null) }

    val filtered = remember(goals, horizonFilter) {
        goals.filter { horizonFilter == "ALL" || it.horizon == horizonFilter }
            .sortedBy { it.status == GoalStatus.COMPLETED.name }
    }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Goals & Milestones", style = MaterialTheme.typography.headlineLarge)
                        Text("${goals.count { it.status == "ACTIVE" }} active • ${milestones.count { it.completed }}/${milestones.size} milestones done", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                    }
                    IconButton(onClick = onOpenAchievements, modifier = Modifier.testTag("open_achievements_btn")) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Achievements Gallery", tint = glass.gold)
                    }
                    Button(onClick = { showCreateGoal = true }, modifier = Modifier.testTag("add_goal_btn")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Goal")
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = viewMode == "Goals",
                        onClick = { viewMode = "Goals" },
                        label = { Text("Goal Journey") },
                        leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = viewMode == "LifeMap",
                        onClick = { viewMode = "LifeMap" },
                        label = { Text("Life Map") },
                        leadingIcon = { Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            if (viewMode == "Goals") {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = horizonFilter == "ALL", onClick = { horizonFilter = "ALL" }, label = { Text("All") })
                        GoalHorizon.entries.forEach { h ->
                            FilterChip(selected = horizonFilter == h.name, onClick = { horizonFilter = h.name }, label = { Text(h.label) })
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Flag,
                        title = "Chart your first horizon",
                        message = "Create a Study or Life goal and connect weighted milestones and daily tasks.",
                        actionLabel = "Create Goal",
                        onAction = { showCreateGoal = true }
                    )
                }
            } else if (viewMode == "LifeMap") {
                item {
                    Text(
                        "LIFE VISION → AREAS → GOALS → MILESTONES → TASKS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                val byArea = filtered.groupBy { WorkspaceMode.safeValueOf(it.area) }
                byArea.forEach { (area, areaGoals) ->
                    item(key = "area_${area.name}") {
                        GlassCard {
                            Text("${area.label} Area", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(10.dp))
                            areaGoals.forEach { g ->
                                val gMilestones = milestones.filter { it.goalId == g.id }
                                val gTasks = tasks.filter { it.goalId == g.id }
                                val pct = (GoalProgressEngine.goalProgress(g.id, milestones, tasks) * 100).toInt()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, bottom = 10.dp)
                                        .border(1.dp, glass.cardBorder, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(g.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Text("$pct%", fontFamily = JetBrainsMono, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    gMilestones.forEach { ms ->
                                        Text(
                                            text = "  └─ ${if (ms.completed) "✓" else "○"} ${ms.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (ms.completed) glass.emerald else glass.mutedText
                                        )
                                    }
                                    Text(
                                        text = "     ${gTasks.count { it.completed }}/${gTasks.size} linked tasks completed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.mutedText,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { goal ->
                    val prog = GoalProgressEngine.goalProgress(goal.id, milestones, tasks)
                    val goalMs = milestones.filter { it.goalId == goal.id }.sortedBy { it.orderIndex }
                    val isDone = goal.status == GoalStatus.COMPLETED.name

                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${goal.area} • ${GoalHorizon.safeValueOf(goal.horizon).label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${(prog * 100).toInt()}%",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) glass.emerald else MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(goal.title, style = MaterialTheme.typography.titleLarge)
                        if (goal.description.isNotBlank()) {
                            Text(goal.description, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        if (goal.targetDate.isNotBlank()) {
                            Text("Target: ${DateKeys.formatShort(goal.targetDate)}", style = MaterialTheme.typography.labelSmall, color = glass.mutedText, modifier = Modifier.padding(top = 4.dp))
                        }

                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { prog },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        // Visual Milestone Journey nodes
                        if (goalMs.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                goalMs.forEach { ms ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .clickable { onToggleMilestone(ms) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("toggle_milestone_${ms.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (ms.completed) glass.emerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (ms.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle milestone",
                                                tint = if (ms.completed) glass.emerald else glass.gold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(ms.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Text("+${ms.xpReward} XP", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = glass.gold)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { addMilestoneForGoal = goal },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+ Milestone")
                            }
                            OutlinedButton(
                                onClick = { onAiBreakdown(goal) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Plan")
                            }
                            if (!isDone) {
                                Button(onClick = { onCompleteGoal(goal) }) {
                                    Text("Done")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGoal) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var area by remember { mutableStateOf(WorkspaceMode.STUDY) }
        var horizon by remember { mutableStateOf(GoalHorizon.MONTHLY) }
        var target by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateGoal = false },
            title = { Text("New Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Why does this matter?") }, maxLines = 2)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target YYYY-MM-DD (optional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkspaceMode.entries.forEach { m ->
                            FilterChip(selected = area == m, onClick = { area = m }, label = { Text(m.label) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GoalHorizon.entries.forEach { h ->
                            FilterChip(selected = horizon == h, onClick = { horizon = h }, label = { Text(h.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveGoal(Goal(title = title.trim(), description = desc.trim(), area = area.name, horizon = horizon.name, targetDate = target.trim()))
                    }
                    showCreateGoal = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateGoal = false }) { Text("Cancel") } }
        )
    }

    addMilestoneForGoal?.let { parent ->
        var title by remember { mutableStateOf("") }
        var weight by remember { mutableStateOf("2") }
        AlertDialog(
            onDismissRequest = { addMilestoneForGoal = null },
            title = { Text("Milestone for ${parent.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Milestone title") }, singleLine = true)
                    OutlinedTextField(value = weight, onValueChange = { weight = it.filter(Char::isDigit) }, label = { Text("Importance weight (1–5)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val w = (weight.toIntOrNull() ?: 2).coerceIn(1, 5)
                        onSaveMilestone(
                            Milestone(
                                goalId = parent.id,
                                title = title.trim(),
                                weight = w,
                                xpReward = XpRules.milestoneXp(w),
                                orderIndex = milestones.count { it.goalId == parent.id }
                            )
                        )
                    }
                    addMilestoneForGoal = null
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addMilestoneForGoal = null }) { Text("Cancel") } }
        )
    }
}
