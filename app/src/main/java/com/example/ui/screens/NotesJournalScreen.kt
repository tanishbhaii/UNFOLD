package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.example.data.model.NoteItem
import com.example.data.model.NoteType
import com.example.domain.DateKeys
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens

@Composable
fun NotesJournalScreen(
    notes: List<NoteItem>,
    onSaveNote: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val glass = LocalGlassTokens.current
    var filter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }
    var showComposer by remember { mutableStateOf(false) }

    val visible = remember(notes, filter, search) {
        notes.filter { n ->
            val fOk = filter == "ALL" || n.noteType == filter
            val sOk = search.isBlank() ||
                n.title.contains(search, ignoreCase = true) ||
                n.content.contains(search, ignoreCase = true)
            fOk && sOk
        }.sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.noteDate })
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                    Text("Notes & Journal", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    Button(onClick = { showComposer = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Write")
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search notes, reflections, ideas…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = filter == "ALL", onClick = { filter = "ALL" }, label = { Text("All") })
                    NoteType.entries.forEach { t ->
                        FilterChip(selected = filter == t.name, onClick = { filter = t.name }, label = { Text(t.label) })
                    }
                }
            }

            if (visible.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.NoteAlt,
                        title = "A quiet space for thoughts",
                        message = "Capture study summaries, daily reflections (+10 XP once daily), or future ideas.",
                        actionLabel = "Write Reflection",
                        onAction = { showComposer = true }
                    )
                }
            } else {
                items(visible, key = { it.id }) { note ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${NoteType.safeValueOf(note.noteType).label} • ${DateKeys.formatShort(note.noteDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                            }
                            IconButton(onClick = { onSaveNote(note.copy(pinned = !note.pinned)) }) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pin note",
                                    tint = if (note.pinned) glass.gold else glass.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = glass.mutedText, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.mutedText,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(NoteType.REFLECTION) }
        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("New Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoteType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = {
                            Text(
                                if (type == NoteType.REFLECTION) "What went well? What matters tomorrow?"
                                else "Write freely…"
                            )
                        },
                        minLines = 3,
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() || content.isNotBlank()) {
                        onSaveNote(
                            NoteItem(
                                title = title.ifBlank { type.label }.trim(),
                                content = content.trim(),
                                noteType = type.name,
                                noteDate = DateKeys.today()
                            )
                        )
                    }
                    showComposer = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("Cancel") } }
        )
    }
}
