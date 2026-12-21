package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.Goal
import com.example.data.model.NoteItem
import com.example.data.model.NoteType
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderMode
import com.example.data.model.TaskItem
import com.example.data.model.WorkspaceMode
import com.example.domain.DateKeys
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glass.cardFill)
            .border(1.dp, glass.cardBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalGlassTokens.current.mutedText
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
fun TaskRowCard(
    task: TaskItem,
    onToggle: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    val priorityColor = when (PriorityLevel.safeValueOf(task.priority)) {
        PriorityLevel.HIGH -> glass.coral
        PriorityLevel.MEDIUM -> glass.gold
        PriorityLevel.LOW -> glass.emerald
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (task.completed) 0.45f else 0.9f))
            .border(1.dp, glass.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.testTag("toggle_task_${task.id}")) {
            Icon(
                imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (task.completed) "Mark incomplete" else "Mark complete",
                tint = if (task.completed) glass.emerald else priorityColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                color = if (task.completed) glass.mutedText else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = task.area.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (task.dueDate.isNotBlank()) {
                    Text(
                        text = DateKeys.formatShort(task.dueDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.mutedText
                    )
                }
                if (task.startTime.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(12.dp), tint = glass.mutedText)
                        Spacer(Modifier.width(2.dp))
                        Text(task.startTime, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                    }
                }
                val remMode = ReminderMode.safeValueOf(task.reminderMode)
                if (remMode != ReminderMode.NONE) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = remMode.label,
                        tint = glass.mutedText,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = glass.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val glass = LocalGlassTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
            .border(1.dp, glass.cardBorder, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    defaultArea: WorkspaceMode,
    defaultReminderMode: ReminderMode,
    goals: List<Goal>,
    onDismiss: () -> Unit,
    onCreateTask: (TaskItem) -> Unit,
    onCreateGoal: (Goal) -> Unit,
    onCreateNote: (NoteItem) -> Unit
) {
    var mode by remember { mutableStateOf("Task") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(DateKeys.today()) }
    var time by remember { mutableStateOf("") }
    var area by remember { mutableStateOf(defaultArea) }
    var priority by remember { mutableStateOf(PriorityLevel.MEDIUM) }
    var reminderMode by remember { mutableStateOf(defaultReminderMode) }
    var selectedGoalId by remember { mutableStateOf(goals.firstOrNull()?.id ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Quick Add", style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Task", "Goal", "Note", "Reflection", "Idea").forEach { kind ->
                    FilterChip(
                        selected = mode == kind,
                        onClick = { mode = kind },
                        label = { Text(kind) },
                        modifier = Modifier.testTag("quick_add_kind_${kind.lowercase()}")
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("$mode title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_title_input")
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text(if (mode == "Reflection") "What went well? What matters tomorrow?" else "Details (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (mode == "Task" || mode == "Goal") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = area == WorkspaceMode.STUDY, onClick = { area = WorkspaceMode.STUDY }, label = { Text("Study") })
                    FilterChip(selected = area == WorkspaceMode.LIFE, onClick = { area = WorkspaceMode.LIFE }, label = { Text("Life") })
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    if (mode == "Task") {
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (mode == "Task") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderMode.entries.forEach { m ->
                        FilterChip(selected = reminderMode == m, onClick = { reminderMode = m }, label = { Text(m.shortLabel) })
                    }
                }
                if (goals.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        goals.take(5).forEach { g ->
                            FilterChip(
                                selected = selectedGoalId == g.id,
                                onClick = { selectedGoalId = if (selectedGoalId == g.id) "" else g.id },
                                label = { Text(g.title.take(18)) },
                                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isEmpty()) return@Button
                    when (mode) {
                        "Task" -> onCreateTask(
                            TaskItem(
                                title = t,
                                description = desc.trim(),
                                area = area.name,
                                priority = priority.name,
                                dueDate = dueDate.trim(),
                                startTime = time.trim(),
                                reminderTime = time.trim(),
                                reminderMode = reminderMode.name,
                                goalId = selectedGoalId
                            )
                        )
                        "Goal" -> onCreateGoal(
                            Goal(
                                title = t,
                                description = desc.trim(),
                                area = area.name,
                                priority = priority.name,
                                targetDate = dueDate.trim(),
                                horizon = "MONTHLY"
                            )
                        )
                        "Note" -> onCreateNote(NoteItem(title = t, content = desc.trim(), noteType = NoteType.QUICK.name))
                        "Reflection" -> onCreateNote(NoteItem(title = t, content = desc.trim(), noteType = NoteType.REFLECTION.name))
                        "Idea" -> onCreateNote(NoteItem(title = t, content = desc.trim(), noteType = NoteType.IDEA.name))
                    }
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quick_add_submit_btn")
            ) {
                Text("Add $mode")
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun ReminderModeDialog(
    current: ReminderMode,
    onSelect: (ReminderMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder Mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReminderMode.entries.forEach { mode ->
                    Surface(
                        color = if (mode == current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(mode); onDismiss() }
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
