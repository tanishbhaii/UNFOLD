package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SessionMode
import com.example.data.model.SessionRecord
import com.example.data.model.Subject
import com.example.data.model.TaskItem
import com.example.domain.DateKeys
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import com.example.viewmodel.FocusUiState
import java.util.Locale

@Composable
fun FocusScreen(
    focusState: FocusUiState,
    tasks: List<TaskItem>,
    subjects: List<Subject>,
    sessions: List<SessionRecord>,
    onSetMode: (SessionMode) -> Unit,
    onSetTargetMinutes: (Int) -> Unit,
    onLinkContext: (taskId: String, title: String, subjectId: String) -> Unit,
    onStartPause: () -> Unit,
    onResetAndSave: (Boolean) -> Unit,
    onToggleAmbient: () -> Unit,
    onSetAmbientKind: (String) -> Unit
) {
    val glass = LocalGlassTokens.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val displaySeconds = if (focusState.mode == SessionMode.STOPWATCH) {
        focusState.elapsedSeconds
    } else {
        (focusState.targetMinutes * 60 - focusState.elapsedSeconds).coerceAtLeast(0)
    }
    val progress = if (focusState.mode == SessionMode.STOPWATCH || focusState.targetMinutes <= 0) {
        ((focusState.elapsedSeconds % 60) / 60f)
    } else {
        (focusState.elapsedSeconds.toFloat() / (focusState.targetMinutes * 60)).coerceIn(0f, 1f)
    }
    val formatted = String.format(Locale.US, "%02d:%02d", displaySeconds / 60, displaySeconds % 60)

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Focus Workspace", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${sessions.sumOf { it.durationMinutes }} total minutes focused • ${sessions.size} sessions logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.mutedText
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(SessionMode.POMODORO, SessionMode.COUNTDOWN, SessionMode.STOPWATCH).forEach { m ->
                        FilterChip(
                            selected = focusState.mode == m,
                            onClick = { onSetMode(m) },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("focus_mode_${m.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(210.dp)) {
                                val stroke = 12.dp.toPx()
                                val inset = stroke
                                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                drawArc(
                                    color = primary.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (focusState.breakDue) glass.emerald else secondary,
                                    startAngle = -90f,
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatted,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 44.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (focusState.breakDue) "Time for a break!" else focusState.linkedTaskTitle.ifBlank { focusState.mode.label },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (focusState.breakDue) glass.emerald else glass.mutedText
                                )
                            }
                        }
                    }

                    if (focusState.mode != SessionMode.STOPWATCH && !focusState.running) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            listOf(15, 25, 45, 60).forEach { min ->
                                FilterChip(
                                    selected = focusState.targetMinutes == min,
                                    onClick = { onSetTargetMinutes(min) },
                                    label = { Text("${min}m") },
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onResetAndSave(false) },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("focus_reset_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        }
                        Spacer(Modifier.width(16.dp))
                        Button(
                            onClick = onStartPause,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("focus_start_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (focusState.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (focusState.running) "Pause" else "Start",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        OutlinedButton(
                            onClick = { onResetAndSave(true) },
                            enabled = focusState.elapsedSeconds >= 30,
                            modifier = Modifier.testTag("focus_save_session_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log")
                        }
                    }
                }
            }

            // Link task or subject
            item {
                GlassCard {
                    Text("Link Session to Task or Subject", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tasks.filter { !it.completed }.take(6).forEach { t ->
                            FilterChip(
                                selected = focusState.linkedTaskId == t.id,
                                onClick = { onLinkContext(t.id, t.title, t.subjectId) },
                                label = { Text(t.title.take(20)) }
                            )
                        }
                        subjects.take(5).forEach { s ->
                            FilterChip(
                                selected = focusState.linkedSubjectId == s.id && focusState.linkedTaskId.isBlank(),
                                onClick = { onLinkContext("", s.name, s.id) },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }
            }

            // Optional Ambient Focus Audio
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = secondary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ambient Focus Sound", style = MaterialTheme.typography.titleMedium)
                            Text("Generated softly on-device (offline)", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        FilterChip(
                            selected = focusState.ambientEnabled,
                            onClick = onToggleAmbient,
                            label = { Text(if (focusState.ambientEnabled) "On" else "Off") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        listOf("Soft Rain", "Warm Hum").forEach { kind ->
                            FilterChip(selected = focusState.ambientKind == kind, onClick = { onSetAmbientKind(kind) }, label = { Text(kind) })
                        }
                    }
                }
            }

            if (sessions.isNotEmpty()) {
                item { Text("Recent Sessions", style = MaterialTheme.typography.titleMedium) }
                items(sessions.sortedByDescending { it.sessionDate + (it.createdAt?.seconds ?: 0L) }.take(8), key = { it.id }) { rec ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title.ifBlank { rec.mode }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${DateKeys.formatShort(rec.sessionDate)} • ${SessionMode.safeValueOf(rec.mode).label}", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                            }
                            Text("${rec.durationMinutes} min", fontFamily = JetBrainsMono, color = secondary)
                        }
                    }
                }
            }
        }
    }
}
