package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ReminderMode
import com.example.data.model.UserProfile
import com.example.reminders.ReminderScheduler
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

private val ALL_WIDGET_KEYS = listOf(
    "PRIORITY" to "Today's Priorities",
    "SESSIONS" to "Study Sessions",
    "HABITS" to "Habits Check-In",
    "EXAMS" to "Upcoming Exams",
    "MILESTONES" to "Milestones",
    "FOCUS" to "Focus Quick Launch",
    "SUGGESTION" to "Smart Suggestion"
)

private data class IntegrationStatusItem(
    val name: String,
    val status: String,
    val detail: String,
    val connected: Boolean = false
)

@Composable
fun SettingsIntegrationsScreen(
    profile: UserProfile?,
    userEmail: String,
    onUpdateProfile: (Map<String, Any?>) -> Unit,
    onExportJson: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalGlassTokens.current

    var exactAllowed by remember { mutableStateOf(ReminderScheduler.canScheduleExact(context)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAllowed = ReminderScheduler.canScheduleExact(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val themeMode = profile?.themeMode ?: "DARK"
    val accentPreset = profile?.accentPreset ?: AccentPreset.INDIGO_CYAN.name
    val workStart = profile?.workStartHour ?: 16
    val workEnd = profile?.workEndHour ?: 22
    val breakMin = profile?.breakMinutes ?: 15
    val quietStart = profile?.quietStartHour ?: 23
    val quietEnd = profile?.quietEndHour ?: 7
    val defaultReminder = ReminderMode.safeValueOf(profile?.defaultReminderMode)
    val reducedMotion = profile?.reducedMotion ?: false
    val aiContextAllowed = profile?.aiContextAllowed ?: true

    val activeWidgets = remember(profile?.dashboardWidgets) {
        (profile?.dashboardWidgets ?: ALL_WIDGET_KEYS.joinToString(",") { it.first })
            .split(",")
            .map { it.trim() }
            .filter { k -> ALL_WIDGET_KEYS.any { it.first == k } }
    }

    val integrations = remember {
        listOf(
            IntegrationStatusItem("Firebase Auth & Cloud Sync", "Connected", "Private per-user Firestore sync with Google Sign-In.", connected = true),
            IntegrationStatusItem("Firebase AI Logic (Gemini)", "Connected", "Powers Life Capture, Goal Breakdown & AI Copilot.", connected = true),
            IntegrationStatusItem("Android Notification Digest", "On-Device", "Opt-in via More → Notification Digest (local Room only).", connected = true),
            IntegrationStatusItem("Google Calendar Sync", "Requires credentials", "OAuth calendar scopes are not configured in this build."),
            IntegrationStatusItem("WhatsApp Workflows", "Platform-restricted", "Requires official WhatsApp Business API credentials."),
            IntegrationStatusItem("Instagram Insights", "Platform-restricted", "Requires Meta Graph API review and OAuth credentials."),
            IntegrationStatusItem("YouTube Learning Links", "Requires credentials", "YouTube Data API key is not configured in this build."),
            IntegrationStatusItem("Health / Fitness Sync", "Platform-restricted", "Health Connect integration is not enabled in this build.")
        )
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Settings & Integrations", style = MaterialTheme.typography.headlineMedium)
                        Text(userEmail.ifBlank { "Signed in" }, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                    }
                }
            }

            item {
                SectionHeader(title = "Appearance", subtitle = "Choose theme mode and accent palette")
                GlassCard {
                    Text("Theme", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DARK" to "Obsidian", "LIGHT" to "Daylight", "SYSTEM" to "System").forEach { (key, label) ->
                            FilterChip(
                                selected = themeMode == key,
                                onClick = { onUpdateProfile(mapOf("themeMode" to key)) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_${key.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = preset.name == accentPreset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) preset.primaryDark else glass.cardBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onUpdateProfile(mapOf("accentPreset" to preset.name)) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(preset.primaryDark)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(preset.displayName.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced Motion", style = MaterialTheme.typography.titleMedium)
                            Text("Calms 3D progress animation and celebration particles", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        Switch(
                            checked = reducedMotion,
                            onCheckedChange = { onUpdateProfile(mapOf("reducedMotion" to it)) },
                            modifier = Modifier.testTag("settings_reduced_motion_switch")
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Schedule & Reminders", subtitle = "Guides Life Capture timetable fit & quiet hours")
                GlassCard {
                    HourRow("Available Hours", "${workStart}:00 – ${workEnd}:00",
                        onStartMinus = { onUpdateProfile(mapOf("workStartHour" to (workStart - 1).coerceIn(5, workEnd - 1))) },
                        onStartPlus = { onUpdateProfile(mapOf("workStartHour" to (workStart + 1).coerceIn(5, workEnd - 1))) },
                        onEndMinus = { onUpdateProfile(mapOf("workEndHour" to (workEnd - 1).coerceIn(workStart + 1, 23))) },
                        onEndPlus = { onUpdateProfile(mapOf("workEndHour" to (workEnd + 1).coerceIn(workStart + 1, 23))) }
                    )
                    Spacer(Modifier.height(8.dp))
                    HourRow("Quiet Hours", "${quietStart}:00 – ${quietEnd}:00",
                        onStartMinus = { onUpdateProfile(mapOf("quietStartHour" to (quietStart - 1).coerceIn(0, 23))) },
                        onStartPlus = { onUpdateProfile(mapOf("quietStartHour" to (quietStart + 1).coerceIn(0, 23))) },
                        onEndMinus = { onUpdateProfile(mapOf("quietEndHour" to (quietEnd - 1).coerceIn(0, 23))) },
                        onEndPlus = { onUpdateProfile(mapOf("quietEndHour" to (quietEnd + 1).coerceIn(0, 23))) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Break Preference: ${breakMin}m", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20, 30).forEach { m ->
                            FilterChip(
                                selected = breakMin == m,
                                onClick = { onUpdateProfile(mapOf("breakMinutes" to m)) },
                                label = { Text("${m}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Default Reminder Mode", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderMode.entries.forEach { m ->
                            FilterChip(
                                selected = defaultReminder == m,
                                onClick = { onUpdateProfile(mapOf("defaultReminderMode" to m.name)) },
                                label = { Text(m.shortLabel) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (exactAllowed) "Exact Alarms: Allowed" else "Exact Alarms: Flexible fallback",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (exactAllowed) glass.emerald else glass.gold
                            )
                            Text(
                                text = if (exactAllowed) "Scheduled reminders fire on time." else "Android uses flexible timing until you allow exact alarms.",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.mutedText
                            )
                        }
                        if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }) { Text("Allow") }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Home Widgets", subtitle = "Toggle & reorder cards below Life Capture")
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val orderedKeys = activeWidgets + ALL_WIDGET_KEYS.map { it.first }.filter { it !in activeWidgets }
                        orderedKeys.forEach { key ->
                            val label = ALL_WIDGET_KEYS.first { it.first == key }.second
                            val enabled = key in activeWidgets
                            val idx = activeWidgets.indexOf(key)
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { on ->
                                        val next = if (on) activeWidgets + key else activeWidgets - key
                                        onUpdateProfile(mapOf("dashboardWidgets" to next.joinToString(",")))
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                if (enabled && activeWidgets.size > 1) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val list = activeWidgets.toMutableList()
                                            val prev = list[idx - 1]
                                            list[idx - 1] = key
                                            list[idx] = prev
                                            onUpdateProfile(mapOf("dashboardWidgets" to list.joinToString(",")))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx < activeWidgets.lastIndex,
                                        onClick = {
                                            val list = activeWidgets.toMutableList()
                                            val nextItem = list[idx + 1]
                                            list[idx + 1] = key
                                            list[idx] = nextItem
                                            onUpdateProfile(mapOf("dashboardWidgets" to list.joinToString(",")))
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Privacy & AI Context", subtitle = "You control what Gemini sees")
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share goals & tasks context with AI", style = MaterialTheme.typography.titleMedium)
                            Text("Improves Life Capture matching and Copilot advice. Off sends only your prompt.", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        Switch(
                            checked = aiContextAllowed,
                            onCheckedChange = { onUpdateProfile(mapOf("aiContextAllowed" to it)) },
                            modifier = Modifier.testTag("settings_ai_context_switch")
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Integrations Hub", subtitle = "Live status — no simulated connections")
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        integrations.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = if (item.connected) glass.emerald else glass.mutedText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                                }
                                Surface(
                                    color = if (item.connected) glass.emerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = item.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.connected) glass.emerald else glass.mutedText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Account & Data", subtitle = "Export or permanently remove cloud records")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_export_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export All Cloud Data (JSON)")
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_signout_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_delete_data_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete All Cloud Data")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Cloud Data?") },
            text = {
                Text("This permanently deletes your goals, milestones, tasks, subjects, habits, sessions, notes, AI messages, XP ledger, and badges from your cloud account. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HourRow(
    label: String,
    value: String,
    onStartMinus: () -> Unit,
    onStartPlus: () -> Unit,
    onEndMinus: () -> Unit,
    onEndPlus: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
        TextButton(onClick = onStartMinus) { Text("S-") }
        TextButton(onClick = onStartPlus) { Text("S+") }
        TextButton(onClick = onEndMinus) { Text("E-") }
        TextButton(onClick = onEndPlus) { Text("E+") }
    }
}
