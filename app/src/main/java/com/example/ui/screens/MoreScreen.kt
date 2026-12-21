package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DoNotDisturbOnTotalSilence
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassTokens

enum class SecondaryRoute(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    STUDY("Study Mode", "Subjects, syllabus, exams, timetable & spaced revision", Icons.Rounded.School),
    COPILOT("AI Copilot", "Chat in English, Hindi & Hinglish with your context", Icons.Rounded.AutoAwesome),
    HABITS("Habits & Routines", "Consistency tracker, rest days & routine runner", Icons.Rounded.LocalFireDepartment),
    NOTES("Notes & Daily Journal", "Quick notes, study notes, checklists & reflections", Icons.Rounded.NoteAlt),
    ACHIEVEMENTS("XP & Badge Gallery", "Milestones, level curve, XP ledger & badges", Icons.Rounded.EmojiEvents),
    ANALYTICS("Analytics & Life Wrapped", "Weekly AI report & private monthly recap", Icons.Rounded.AutoGraph),
    ATTENTION("Notification Digest", "Opt-in on-device attention companion & nudges", Icons.Rounded.DoNotDisturbOnTotalSilence),
    SETTINGS("Settings & Integrations", "Themes, dashboard, reminders, privacy & export", Icons.Rounded.Settings)
}

@Composable
fun MoreScreen(
    onOpenRoute: (SecondaryRoute) -> Unit
) {
    val glass = LocalGlassTokens.current
    val accents = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        glass.gold,
        glass.emerald,
        glass.gold,
        MaterialTheme.colorScheme.secondary,
        glass.coral,
        MaterialTheme.colorScheme.primary
    )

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Explore Ecosystem", style = MaterialTheme.typography.headlineLarge)
                Text("Every module connects back to your goals and daily progress.", style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
            }
            items(SecondaryRoute.entries.withIndex().toList(), key = { it.value.name }) { (idx, route) ->
                val tint: Color = accents[idx % accents.size]
                GlassCard(
                    onClick = { onOpenRoute(route) },
                    modifier = Modifier.testTag("more_${route.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(route.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(route.title, style = MaterialTheme.typography.titleMedium)
                            Text(route.subtitle, style = MaterialTheme.typography.bodySmall, color = glass.mutedText)
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = null,
                            tint = glass.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
