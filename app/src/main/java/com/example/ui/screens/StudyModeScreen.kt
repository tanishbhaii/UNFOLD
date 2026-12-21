package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Examination
import com.example.data.model.SessionMode
import com.example.data.model.Subject
import com.example.domain.DateKeys
import com.example.domain.GoalProgressEngine
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@Composable
fun StudyModeScreen(
    subjects: List<Subject>,
    chapters: List<Chapter>,
    exams: List<Examination>,
    onSaveSubject: (Subject) -> Unit,
    onSaveChapter: (Chapter) -> Unit,
    onLogRevision: (Chapter, Int) -> Unit,
    onSaveExam: (Examination) -> Unit,
    onLogStudySession: (SessionMode, String, Int, String, String, String, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val glass = LocalGlassTokens.current
    var tab by remember { mutableStateOf("Syllabus") }
    var showAddSubject by remember { mutableStateOf(false) }
    var addChapterFor by remember { mutableStateOf<Subject?>(null) }
    var reviseChapter by remember { mutableStateOf<Chapter?>(null) }
    var showAddExam by remember { mutableStateOf(false) }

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
                    Text("Study Mode", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    Button(onClick = { if (tab == "Exams") showAddExam = true else showAddSubject = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (tab == "Exams") "Exam" else "Subject")
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Syllabus", "Revision", "Exams").forEach { t ->
                        FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t) })
                    }
                }
            }

            when (tab) {
                "Syllabus" -> {
                    if (subjects.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.School,
                                title = "Add your first subject",
                                message = "Track chapters, honest mastery confidence, and spaced revisions.",
                                actionLabel = "Add Subject",
                                onAction = { showAddSubject = true }
                            )
                        }
                    } else {
                        items(subjects, key = { it.id }) { subject ->
                            val subChapters = chapters.filter { it.subjectId == subject.id }
                            val prog = GoalProgressEngine.subjectProgress(subChapters)
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(subject.name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "${subChapters.count { it.status == "COMPLETED" }}/${subChapters.size} chapters completed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.mutedText
                                        )
                                    }
                                    Text("${(prog * 100).toInt()}%", fontFamily = JetBrainsMono, color = MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                                )
                                if (subChapters.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        subChapters.forEach { ch ->
                                            val st = ChapterStatus.safeValueOf(ch.status)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ch.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                    Text(
                                                        "${st.label} • Confidence ${ch.confidence}/5 • ${ch.revisionCount} rev",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = glass.mutedText
                                                    )
                                                }
                                                TextButton(onClick = { reviseChapter = ch }) { Text("Revise") }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(onClick = { addChapterFor = subject }, modifier = Modifier.fillMaxWidth()) {
                                    Text("+ Add Chapter / Topic")
                                }
                            }
                        }
                    }
                }

                "Revision" -> {
                    val due = chapters.filter { it.nextRevisionDate.isNotBlank() || it.status == "NEEDS_REVISION" }
                        .sortedBy { it.nextRevisionDate.ifBlank { "9999-99-99" } }
                    if (due.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.MenuBook,
                                title = "No revisions queued yet",
                                message = "Log a chapter review from Syllabus to schedule spaced repetition based on your real confidence."
                            )
                        }
                    } else {
                        items(due, key = { it.id }) { ch ->
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ch.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Next review: ${if (ch.nextRevisionDate.isNotBlank()) DateKeys.formatShort(ch.nextRevisionDate) else "Today"} • Confidence ${ch.confidence}/5",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.mutedText
                                        )
                                    }
                                    Button(onClick = { reviseChapter = ch }) { Text("Log Review") }
                                }
                            }
                        }
                    }
                }

                "Exams" -> {
                    if (exams.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Rounded.School,
                                title = "No exams scheduled",
                                message = "Add upcoming tests or submission dates for live countdowns on Home.",
                                actionLabel = "Add Exam",
                                onAction = { showAddExam = true }
                            )
                        }
                    } else {
                        items(exams.sortedBy { it.examDate }, key = { it.id }) { ex ->
                            val days = DateKeys.daysUntil(ex.examDate)
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ex.title, style = MaterialTheme.typography.titleLarge)
                                        Text("Date: ${DateKeys.formatShort(ex.examDate)}", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                        if (ex.syllabusNotes.isNotBlank()) {
                                            Text(ex.syllabusNotes, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                        }
                                    }
                                    Text(
                                        text = when {
                                            days == null -> ""
                                            days < 0 -> "Past"
                                            days == 0L -> "TODAY"
                                            else -> "${days}d"
                                        },
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = glass.coral
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSubject) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("New Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Subject name (e.g., Physics)") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) onSaveSubject(Subject(name = name.trim(), code = code.trim()))
                    showAddSubject = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSubject = false }) { Text("Cancel") } }
        )
    }

    addChapterFor?.let { sub ->
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addChapterFor = null },
            title = { Text("Add Chapter to ${sub.name}") },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter or topic name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveChapter(Chapter(subjectId = sub.id, title = title.trim(), orderIndex = chapters.count { it.subjectId == sub.id }))
                    }
                    addChapterFor = null
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addChapterFor = null }) { Text("Cancel") } }
        )
    }

    reviseChapter?.let { ch ->
        var confidence by remember { mutableStateOf(3) }
        var status by remember { mutableStateOf(ChapterStatus.safeValueOf(ch.status)) }
        AlertDialog(
            onDismissRequest = { reviseChapter = null },
            title = { Text("Review: ${ch.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Honest self-confidence after practice (sets next review spacing):", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { lvl ->
                            FilterChip(selected = confidence == lvl, onClick = { confidence = lvl }, label = { Text("$lvl") })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChapterStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogRevision(ch.copy(status = status.name), confidence)
                    onLogStudySession(SessionMode.STUDY, "Revised ${ch.title}", 25, "", ch.subjectId, ch.id, confidence)
                    reviseChapter = null
                }) { Text("Log Review") }
            },
            dismissButton = { TextButton(onClick = { reviseChapter = null }) { Text("Cancel") } }
        )
    }

    if (showAddExam) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(DateKeys.plusDays(14)) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddExam = false },
            title = { Text("Add Examination") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam title") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Syllabus notes (optional)") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) onSaveExam(Examination(title = title.trim(), examDate = date.trim(), syllabusNotes = notes.trim()))
                    showAddExam = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddExam = false }) { Text("Cancel") } }
        )
    }
}
