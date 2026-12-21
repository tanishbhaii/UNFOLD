package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CaptureEntityType
import com.example.data.model.CaptureProposalItem
import com.example.data.model.LifeCapturePreview
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderMode
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeCapturePreviewSheet(
    preview: LifeCapturePreview,
    onUpdateItem: (String, (CaptureProposalItem) -> CaptureProposalItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onApproveSingle: (String) -> Unit,
    onApproveSelected: () -> Unit,
    onApproveAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalGlassTokens.current
    var editingItem by remember { mutableStateOf<CaptureProposalItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Plan Preview",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Nothing is saved until you approve • ${preview.detectedLanguage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.mutedText
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("preview_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Reject and close")
                }
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = preview.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (preview.clarificationQuestions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = glass.gold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = glass.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Quick Clarifications (No dates invented)",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.gold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        preview.clarificationQuestions.forEach { q ->
                            Text("• $q", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(preview.items, key = { it.id }) { item ->
                    ProposalItemCard(
                        item = item,
                        onToggleSelect = { checked ->
                            onUpdateItem(item.id) { it.copy(selected = checked) }
                        },
                        onEdit = { editingItem = item },
                        onRemove = { onRemoveItem(item.id) },
                        onApproveOne = { onApproveSingle(item.id) }
                    )
                }

                if (preview.suggestedSchedule.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Suggested Schedule Fit (Estimates)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (preview.overloadWarning.isNotBlank()) {
                            Text(
                                text = preview.overloadWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.gold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            preview.suggestedSchedule.forEach { slot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (slot.isBreak) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (slot.isBreak) glass.mutedText else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${slot.startTime} – ${slot.endTime}",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${slot.title} (${slot.durationMinutes}m est.)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (slot.isBreak) glass.mutedText else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            val selectedCount = preview.items.count { it.selected && !it.approved }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("preview_reject_btn")
                ) {
                    Text("Reject")
                }
                OutlinedButton(
                    onClick = onApproveSelected,
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_approve_selected_btn")
                ) {
                    Text("Approve ($selectedCount)")
                }
                Button(
                    onClick = onApproveAll,
                    enabled = preview.items.any { !it.approved },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_confirm_all_btn")
                ) {
                    Text("Confirm All")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    editingItem?.let { current ->
        ProposalEditDialog(
            item = current,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onUpdateItem(current.id) { updated }
                editingItem = null
            }
        )
    }
}

@Composable
private fun ProposalItemCard(
    item: CaptureProposalItem,
    onToggleSelect: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onApproveOne: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (item.approved) 0.35f else 0.7f))
            .border(
                1.dp,
                if (item.entityType == CaptureEntityType.PROGRESS_UPDATE) glass.emerald.copy(alpha = 0.55f)
                else glass.cardBorder,
                shape
            )
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = item.selected && !item.approved,
                onCheckedChange = onToggleSelect,
                enabled = !item.approved
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = item.entityType.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = item.priority.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (item.priority) {
                            PriorityLevel.HIGH -> glass.coral
                            PriorityLevel.MEDIUM -> glass.gold
                            PriorityLevel.LOW -> glass.emerald
                        }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (item.approved) {
                Icon(Icons.Rounded.Check, contentDescription = "Approved", tint = glass.emerald, modifier = Modifier.padding(8.dp))
            } else {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_proposal_${item.id}")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit suggestion", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag("remove_proposal_${item.id}")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove suggestion", tint = glass.coral, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (item.description.isNotBlank()) {
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = glass.mutedText,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (item.suggestedDate.isNotBlank()) "Date: ${item.suggestedDate}" else "Date: Needs input",
                style = MaterialTheme.typography.bodySmall,
                color = if (item.isDateUnclear && item.suggestedDate.isBlank()) glass.gold else glass.mutedText
            )
            if (item.suggestedTime.isNotBlank()) {
                Text("• ${item.suggestedTime}", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
            }
            if (item.estimatedDurationMinutes > 0) {
                Text("• ~${item.estimatedDurationMinutes}m est.", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
            }
            if (item.parentGoalOrSubject.isNotBlank()) {
                Text("• ${item.parentGoalOrSubject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(12.dp), tint = glass.mutedText)
                Spacer(Modifier.width(3.dp))
                Text(item.reminderMode.shortLabel, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
            }
        }

        if (!item.approved) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onApproveOne) {
                    Text(
                        if (item.entityType == CaptureEntityType.PROGRESS_UPDATE) "Confirm Update" else "Approve Item",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ProposalEditDialog(
    item: CaptureProposalItem,
    onDismiss: () -> Unit,
    onSave: (CaptureProposalItem) -> Unit
) {
    var title by remember { mutableStateOf(item.title) }
    var desc by remember { mutableStateOf(item.description) }
    var date by remember { mutableStateOf(item.suggestedDate) }
    var time by remember { mutableStateOf(item.suggestedTime) }
    var dur by remember { mutableStateOf(item.estimatedDurationMinutes.toString()) }
    var parent by remember { mutableStateOf(item.parentGoalOrSubject) }
    var milestone by remember { mutableStateOf(item.suggestedMilestone) }
    var type by remember { mutableStateOf(item.entityType) }
    var priority by remember { mutableStateOf(item.priority) }
    var reminderMode by remember { mutableStateOf(item.reminderMode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Proposal") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dur, onValueChange = { dur = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = parent, onValueChange = { parent = it }, label = { Text("Goal / Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = milestone, onValueChange = { milestone = it }, label = { Text("Milestone (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CaptureEntityType.entries.forEach { entry ->
                        FilterChip(selected = type == entry, onClick = { type = entry }, label = { Text(entry.label) })
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Reminder Mode", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderMode.entries.forEach { m ->
                        FilterChip(selected = reminderMode == m, onClick = { reminderMode = m }, label = { Text(m.shortLabel) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    item.copy(
                        title = title.ifBlank { item.title },
                        description = desc,
                        suggestedDate = date,
                        suggestedTime = time,
                        estimatedDurationMinutes = dur.toIntOrNull() ?: item.estimatedDurationMinutes,
                        parentGoalOrSubject = parent,
                        suggestedMilestone = milestone,
                        entityType = type,
                        priority = priority,
                        reminderMode = reminderMode,
                        isDateUnclear = date.isBlank()
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
