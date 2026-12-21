package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.Habit
import com.example.data.model.Routine
import com.example.domain.DateKeys
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import org.json.JSONArray
import java.time.LocalDate

@Composable
fun HabitsRoutinesScreen(
    habits: List<Habit>,
    routines: List<Routine>,
    onSaveHabit: (Habit) -> Unit,
    onToggleHabitToday: (Habit) -> Unit,
    onSaveRoutine: (Routine) -> Unit,
    onCompleteRoutine: (Routine) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val glass = LocalGlassTokens.current
    val today = DateKeys.today()
    var tab by remember { mutableStateOf("Habits") }
    var showAddHabit by remember { mutableStateOf(false) }
    var showAddRoutine by remember { mutableStateOf(false) }
    var runningRoutine by remember { mutableStateOf<Routine?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                    Text("Habits & Routines", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    Button(onClick = { if (tab == "Habits") showAddHabit = true else showAddRoutine = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (tab == "Habits") "Habit" else "Routine")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "Habits", onClick = { tab = "Habits" }, label = { Text("Habits") })
                    FilterChip(selected = tab == "Routines", onClick = { tab = "Routines" }, label = { Text("Routine Builder") })
                }
            }

            if (tab == "Habits") {
                if (habits.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.LocalFireDepartment,
                            title = "Build gentle consistency",
                            message = "Missing a day never deletes your progress or badges. Add a healthy habit to start.",
                            actionLabel = "Add Habit",
                            onAction = { showAddHabit = true }
                        )
                    }
                } else {
                    items(habits, key = { it.id }) { habit ->
                        val dates = habit.completedDatesSet()
                        val doneToday = today in dates
                        val last7 = (0L..6L).map { LocalDate.now().minusDays(it).toString() }.reversed()
                        val consistency = ((last7.count { it in dates } / 7f) * 100).toInt()
                        GlassCard(onClick = { onToggleHabitToday(habit) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle habit",
                                    tint = if (doneToday) glass.emerald else glass.mutedText
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${habit.streakCount}d streak • $consistency% last 7 days", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                last7.forEach { d ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (d in dates) glass.emerald else MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (routines.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.PlayArrow,
                            title = "Group habits into a Routine",
                            message = "Create a Morning or Evening flow you can check off step-by-step.",
                            actionLabel = "Create Routine",
                            onAction = { showAddRoutine = true }
                        )
                    }
                } else {
                    items(routines, key = { it.id }) { rt ->
                        val steps = parseSteps(rt.stepsJson)
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rt.title, style = MaterialTheme.typography.titleLarge)
                                    Text("${rt.timeOfDay} • ${steps.size} steps", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                    if (rt.lastCompletedDate == today) {
                                        Text("Completed today", style = MaterialTheme.typography.labelSmall, color = glass.emerald)
                                    }
                                }
                                Button(onClick = { runningRoutine = rt }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("7") }
        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            title = { Text("New Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit (e.g., Drink water / Walk 20m)") }, singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("Target days per week (1–7)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) onSaveHabit(Habit(title = title.trim(), targetPerWeek = (target.toIntOrNull() ?: 7).coerceIn(1, 7)))
                    showAddHabit = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddHabit = false }) { Text("Cancel") } }
        )
    }

    if (showAddRoutine) {
        var title by remember { mutableStateOf("") }
        var timeOfDay by remember { mutableStateOf("Morning") }
        var stepsText by remember { mutableStateOf("Drink water\nReview daily goals\nStart first block") }
        AlertDialog(
            onDismissRequest = { showAddRoutine = false },
            title = { Text("Build Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Routine name") }, singleLine = true)
                    OutlinedTextField(value = timeOfDay, onValueChange = { timeOfDay = it }, label = { Text("Time of day") }, singleLine = true)
                    OutlinedTextField(value = stepsText, onValueChange = { stepsText = it }, label = { Text("Steps (one per line)") }, minLines = 3, maxLines = 6)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val arr = JSONArray()
                        stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { arr.put(it) }
                        onSaveRoutine(Routine(title = title.trim(), timeOfDay = timeOfDay.trim(), stepsJson = arr.toString()))
                    }
                    showAddRoutine = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRoutine = false }) { Text("Cancel") } }
        )
    }

    runningRoutine?.let { rt ->
        val steps = parseSteps(rt.stepsJson)
        var checked by remember(rt.id) { mutableStateOf(emptySet<Int>()) }
        AlertDialog(
            onDismissRequest = { runningRoutine = null },
            title = { Text(rt.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { checked = if (idx in checked) checked - idx else checked + idx },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = idx in checked, onCheckedChange = { checked = if (it) checked + idx else checked - idx })
                            Text(step, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCompleteRoutine(rt)
                    runningRoutine = null
                }) { Text("Complete (${checked.size}/${steps.size})") }
            },
            dismissButton = { TextButton(onClick = { runningRoutine = null }) { Text("Close") } }
        )
    }
}

private fun parseSteps(json: String): List<String> = try {
    val arr = JSONArray(json)
    (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
} catch (_: Exception) {
    emptyList()
}
