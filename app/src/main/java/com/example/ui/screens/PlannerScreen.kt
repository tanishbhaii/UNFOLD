package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CalendarEvent
import com.example.data.model.RecoverySuggestion
import com.example.data.model.TaskItem
import com.example.domain.DateKeys
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.TaskRowCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import java.time.LocalDate

@Composable
fun PlannerScreen(
    tasks: List<TaskItem>,
    events: List<CalendarEvent>,
    recoverySuggestions: List<RecoverySuggestion>,
    onToggleTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveEvent: (CalendarEvent) -> Unit,
    onTriggerRecovery: () -> Unit,
    onApplyRecovery: (Set<String>) -> Unit,
    onQuickAdd: () -> Unit
) {
    val glass = LocalGlassTokens.current
    var viewTab by remember { mutableStateOf("Daily") }
    var areaFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("OPEN") }
    var showAddEvent by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val filteredTasks = remember(tasks, viewTab, areaFilter, statusFilter) {
        tasks.filter { task ->
            val areaOk = areaFilter == "ALL" || task.area == areaFilter
            val statusOk = when (statusFilter) {
                "OPEN" -> !task.completed
                "DONE" -> task.completed
                else -> true
            }
            val date = DateKeys.parseOrNull(task.dueDate)
            val windowOk = when (viewTab) {
                "Daily" -> date == today || task.dueDate.isBlank()
                "Weekly" -> date == null || (!date.isBefore(DateKeys.startOfWeek()) && !date.isAfter(DateKeys.endOfWeek()))
                "Monthly" -> date == null || (date.year == today.year && date.month == today.month)
                else -> true
            }
            areaOk && statusOk && windowOk
        }.sortedWith(
            compareBy<TaskItem> { it.completed }
                .thenBy { it.dueDate.ifBlank { "9999-99-99" } }
                .thenBy { it.startTime.ifBlank { "99:99" } }
        )
    }

    val overdueCount = tasks.count {
        !it.completed && DateKeys.parseOrNull(it.dueDate)?.isBefore(today) == true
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
                        Text("Planner & Calendar", style = MaterialTheme.typography.headlineLarge)
                        Text("${filteredTasks.size} planned items • ${events.size} blocks", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                    }
                    OutlinedButton(onClick = { showAddEvent = true }, modifier = Modifier.testTag("planner_add_event_btn")) {
                        Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Block")
                    }
                }
            }

            // Horizon tabs
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Daily", "Weekly", "Monthly", "Yearly").forEach { tab ->
                        FilterChip(
                            selected = viewTab == tab,
                            onClick = { viewTab = tab },
                            label = { Text(tab) },
                            modifier = Modifier.testTag("planner_tab_${tab.lowercase()}")
                        )
                    }
                }
            }

            // Filters
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "STUDY" to "Study", "LIFE" to "Life").forEach { (k, label) ->
                        FilterChip(selected = areaFilter == k, onClick = { areaFilter = k }, label = { Text(label) })
                    }
                    listOf("OPEN" to "Open", "DONE" to "Completed", "ALL" to "Any Status").forEach { (k, label) ->
                        FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(label) })
                    }
                }
            }

            // Smart Recovery Banner
            if (overdueCount > 0) {
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = glass.gold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Plan Recovery", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$overdueCount unfinished task(s) from earlier. No pressure — rebalance cleanly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.mutedText
                                )
                            }
                            Button(onClick = onTriggerRecovery, modifier = Modifier.testTag("smart_recovery_btn")) {
                                Text("Review")
                            }
                        }
                    }
                }
            }

            if (events.isNotEmpty()) {
                item {
                    Text("Time Blocks", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                }
                items(events.sortedBy { it.eventDate + it.startTime }, key = { "ev_${it.id}" }) { ev ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                Text("${DateKeys.formatShort(ev.eventDate)} • ${ev.startTime} (${ev.durationMinutes}m)", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                            }
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(999.dp)) {
                                Text(ev.area, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Nothing queued here yet",
                        message = "Use Quick Add or Life Capture on Home to schedule tasks and study blocks.",
                        actionLabel = "Add Task",
                        onAction = onQuickAdd
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    TaskRowCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }
    }

    if (recoverySuggestions.isNotEmpty()) {
        var selectedIds by remember(recoverySuggestions) {
            mutableStateOf(recoverySuggestions.map { it.taskId }.toSet())
        }
        AlertDialog(
            onDismissRequest = { onApplyRecovery(emptySet()) },
            title = { Text("Suggested Plan Recovery") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recoverySuggestions.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = s.taskId in selectedIds,
                                onCheckedChange = { c ->
                                    selectedIds = if (c) selectedIds + s.taskId else selectedIds - s.taskId
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${s.action} → ${DateKeys.formatShort(s.suggestedDate)} (${s.suggestedDurationMinutes}m) • ${s.reason}", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onApplyRecovery(selectedIds) }) { Text("Apply (${selectedIds.size})") }
            },
            dismissButton = { TextButton(onClick = { onApplyRecovery(emptySet()) }) { Text("Skip") } }
        )
    }

    if (showAddEvent) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(DateKeys.today()) }
        var time by remember { mutableStateOf("16:00") }
        var duration by remember { mutableStateOf("60") }
        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text("Add Calendar Block") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveEvent(CalendarEvent(title = title.trim(), eventDate = date, startTime = time, durationMinutes = duration.toIntOrNull() ?: 60))
                        }
                        showAddEvent = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddEvent = false }) { Text("Cancel") } }
        )
    }
}
