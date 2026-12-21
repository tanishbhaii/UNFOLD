package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.attention.AttentionPrefs
import com.example.data.local.AttentionRuleEntity
import com.example.data.local.DigestEntryEntity
import com.example.data.local.NudgeLogEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AttentionDigestScreen(
    accessGranted: Boolean,
    previewOptIn: Boolean,
    storeDigest: Boolean,
    cooldownMin: Int,
    rules: List<AttentionRuleEntity>,
    entries: List<DigestEntryEntity>,
    nudges: List<NudgeLogEntity>,
    onRefreshAccess: () -> Unit,
    onSetPreviewOptIn: (Boolean) -> Unit,
    onSetStoreDigest: (Boolean) -> Unit,
    onSetCooldown: (Int) -> Unit,
    onTogglePackage: (String, String, Boolean) -> Unit,
    onClearDigest: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalGlassTokens.current
    var showPreviewWarning by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshAccess()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val ruleMap = remember(rules) { rules.associateBy { it.packageName } }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("attention_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Notification Digest", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "On-device only • Never uploaded to cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (accessGranted) glass.emerald else glass.gold,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (accessGranted) "Notification Access Active" else "Opt-in Permission Needed",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (accessGranted) {
                                    "Only your selected apps below are processed locally on this device."
                                } else {
                                    "Enable Notification Access in Android Settings to summarize allowlisted alerts and nudge gently during Focus."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.mutedText
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attention_open_settings_btn")
                    ) {
                        Text(if (accessGranted) "Manage Android Access" else "Enable Notification Access")
                    }
                }
            }

            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Store local digest", style = MaterialTheme.typography.titleMedium)
                            Text("Keep summaries on this device only (Room)", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        Switch(
                            checked = storeDigest,
                            onCheckedChange = onSetStoreDigest,
                            modifier = Modifier.testTag("attention_store_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Short message previews", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (previewOptIn) "Up to 100 chars saved locally" else "Metadata-only (recommended default)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (previewOptIn) glass.gold else glass.mutedText
                            )
                        }
                        Switch(
                            checked = previewOptIn,
                            onCheckedChange = { enable ->
                                if (enable) showPreviewWarning = true else onSetPreviewOptIn(false)
                            },
                            modifier = Modifier.testTag("attention_preview_switch")
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Gentle focus nudge cooldown", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 20, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = cooldownMin == mins,
                                onClick = { onSetCooldown(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Allowlisted Apps",
                    subtitle = "No other apps are ever read"
                )
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AttentionPrefs.supportedPackages.forEach { (pkg, label) ->
                            val enabled = ruleMap[pkg]?.monitored ?: false
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.bodyLarge)
                                    Text(pkg, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, color = glass.mutedText)
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onTogglePackage(pkg, label, it) },
                                    modifier = Modifier.testTag("attention_pkg_$label")
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recent Local Digest",
                    subtitle = "${entries.size} entries on device",
                    actionLabel = if (entries.isNotEmpty() || nudges.isNotEmpty()) "Clear All" else null,
                    onAction = { showClearConfirm = true }
                )
            }

            if (entries.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.NotificationsOff,
                        title = "No digest entries yet",
                        message = "Turn on Notification Access and allowlist apps above. Summaries stay private on your phone."
                    )
                }
            } else {
                items(entries.take(25), key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                            .border(1.dp, glass.cardBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.appLabel, style = MaterialTheme.typography.titleMedium)
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(999.dp)) {
                                    Text(entry.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            if (entry.snippet.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(entry.snippet, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                            } else {
                                Text("Metadata only (no body saved)", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                            }
                        }
                        Text(
                            text = timeFmt.format(Date(entry.timestampMillis)),
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            if (nudges.isNotEmpty()) {
                item {
                    SectionHeader(title = "Gentle Focus Nudges", subtitle = "Shown only while Focus is active and outside quiet hours")
                }
                items(nudges.take(10), key = { it.id }) { nudge ->
                    GlassCard {
                        Text(nudge.message, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${nudge.packageName} • ${timeFmt.format(Date(nudge.timestampMillis))}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attention_clear_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Local Digest & Nudge Log")
                }
            }
        }
    }

    if (showPreviewWarning) {
        AlertDialog(
            onDismissRequest = { showPreviewWarning = false },
            title = { Text("Enable Message Previews?") },
            text = {
                Text("By default UNFOLD only stores app name, category, and timestamp. Turning this on saves up to 100 characters of notification text strictly in local on-device storage.")
            },
            confirmButton = {
                Button(onClick = {
                    onSetPreviewOptIn(true)
                    showPreviewWarning = false
                }) { Text("Enable Locally") }
            },
            dismissButton = {
                TextButton(onClick = { showPreviewWarning = false }) { Text("Keep Metadata-Only") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Local Digest?") },
            text = { Text("This deletes all stored notification summaries and focus nudge logs on this device.") },
            confirmButton = {
                Button(onClick = {
                    onClearDigest()
                    showClearConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
