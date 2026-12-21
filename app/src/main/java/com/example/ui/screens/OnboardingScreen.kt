package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.WorkspaceMode
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@Composable
fun OnboardingScreen(
    initialName: String,
    onFinish: (Map<String, Any?>) -> Unit
) {
    val glass = LocalGlassTokens.current
    var name by remember { mutableStateOf(initialName.ifBlank { "Student" }) }
    var course by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(WorkspaceMode.STUDY) }
    var hours by remember { mutableFloatStateOf(4f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(8.dp))
                Text("Personalize UNFOLD", style = MaterialTheme.typography.headlineLarge)
            }
            Text(
                "A quick setup so Life Capture and your planner match your real routine. You can change everything later.",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.mutedText
            )

            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text("Class, course, or year (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("School / college (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Default workspace", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkspaceMode.entries.forEach { ws ->
                            FilterChip(
                                selected = mode == ws,
                                onClick = { mode = ws },
                                label = { Text("${ws.label} Mode") },
                                modifier = Modifier.testTag("onboarding_mode_${ws.name.lowercase()}")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Focused hours available per day", style = MaterialTheme.typography.labelLarge)
                        Text("${hours.toInt()} hrs", fontFamily = JetBrainsMono, color = MaterialTheme.colorScheme.secondary)
                    }
                    Slider(
                        value = hours,
                        onValueChange = { hours = it },
                        valueRange = 1f..10f,
                        steps = 8
                    )
                }
            }

            Button(
                onClick = {
                    onFinish(
                        mapOf(
                            "displayName" to name.trim().ifBlank { "Student" },
                            "courseOrGrade" to course.trim(),
                            "institution" to institution.trim(),
                            "workspaceMode" to mode.name,
                            "availableHoursPerDay" to hours.toDouble(),
                            "onboardingCompleted" to true
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_finish_btn")
            ) {
                Text("Start Unfolding", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
