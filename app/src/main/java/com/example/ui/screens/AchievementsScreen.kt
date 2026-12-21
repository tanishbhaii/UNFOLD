package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BadgeProgressState
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.domain.DateKeys
import com.example.domain.XpRules
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AchievementsScreen(
    profile: UserProfile?,
    badgeStates: List<BadgeProgressState>,
    xpTransactions: List<XpTransaction>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val glass = LocalGlassTokens.current
    val totalXp = profile?.totalXp ?: 0L
    val level = XpRules.levelForXp(totalXp)
    val levelProgress = XpRules.progressInCurrentLevel(totalXp)
    val nextLevelXp = XpRules.xpThresholdForLevel(level + 1)
    val unlockedCount = badgeStates.count { it.unlocked }

    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember(badgeStates) {
        listOf("All") + badgeStates.map { it.definition.category }.distinct()
    }
    val visibleBadges = remember(badgeStates, selectedCategory) {
        if (selectedCategory == "All") badgeStates
        else badgeStates.filter { it.definition.category == selectedCategory }
    }
    val recentXp = remember(xpTransactions) {
        xpTransactions.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(20)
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("achievements_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("XP & Badge Gallery", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Idempotent rewards with fair daily caps",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.testTag("achievements_level_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(glass.gold.copy(alpha = 0.18f))
                                .border(1.5.dp, glass.gold.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$level",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineMedium,
                                color = glass.gold
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Level $level", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "$totalXp XP total • Next level at $nextLevelXp XP",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.mutedText
                            )
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { levelProgress },
                                color = glass.gold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadgePill("Unlocked", "$unlockedCount / ${badgeStates.size}")
                        StatBadgePill("Daily Task Cap", "${XpRules.MAX_REWARDED_TASKS_PER_DAY}/day")
                        StatBadgePill("Session Cap", "${XpRules.MAX_REWARDED_SESSIONS_PER_DAY}/day")
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Badges",
                    subtitle = "$unlockedCount earned from real activity"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("badge_filter_${cat.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            items(visibleBadges, key = { it.definition.key }) { state ->
                val def = state.definition
                val ratio = (state.currentCount.toFloat() / def.targetCount.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (state.unlocked) glass.gold.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = if (state.unlocked) "Unlocked badge" else "Locked badge",
                                tint = if (state.unlocked) glass.gold else glass.mutedText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(def.title, style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    color = if (state.unlocked) glass.emerald.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (state.unlocked) "Earned" else "${state.currentCount}/${def.targetCount}",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.unlocked) glass.emerald else glass.mutedText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = def.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.mutedText
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (state.unlocked && state.unlockedDate.isNotBlank()) {
                                    "Criteria: ${def.criteriaLabel} • Unlocked ${DateKeys.formatShort(state.unlockedDate)}"
                                } else {
                                    "Criteria: ${def.criteriaLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            if (!state.unlocked) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "XP Ledger",
                    subtitle = "Recent verified rewards"
                )
            }

            if (recentXp.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Star,
                        title = "No XP recorded yet",
                        message = "Complete a task, focus session, chapter, or milestone to start your ledger."
                    )
                }
            } else {
                items(recentXp, key = { it.id.ifBlank { it.eventKey } }) { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f))
                            .border(1.dp, glass.cardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.sourceTitle.ifBlank { tx.sourceType }, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${tx.sourceType} • ${DateKeys.formatShort(tx.awardedDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.mutedText
                            )
                        }
                        Text(
                            text = "+${tx.amount} XP",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.emerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgePill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = LocalGlassTokens.current.mutedText)
            Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelLarge)
        }
    }
}
