package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CelebrationEvent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MilestoneCelebrationOverlay(
    event: CelebrationEvent?,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassTokens.current
    val burst = remember(event?.id) { Animatable(0f) }

    LaunchedEffect(event?.id) {
        if (event != null) {
            haptics.performHapticFeedback(
                if (event.isMajor) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
            if (!reducedMotion) {
                burst.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))
            }
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.7f)),
        exit = fadeOut(tween(180))
    ) {
        if (event != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onDismiss)
                    .testTag("celebration_overlay"),
                contentAlignment = Alignment.Center
            ) {
                if (!reducedMotion) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val palette = listOf(
                            Color(0xFF6C7CFF), Color(0xFF22D3EE),
                            Color(0xFFF59E0B), Color(0xFF34D399)
                        )
                        val progress = burst.value
                        val count = if (event.isMajor) 28 else 14
                        for (i in 0 until count) {
                            val angle = (i * (360f / count)) * Math.PI / 180.0
                            val dist = (80f + (i % 5) * 42f) * progress * density
                            val px = c.x + (cos(angle) * dist).toFloat()
                            val py = c.y + (sin(angle) * dist).toFloat() + (progress * progress * 70f)
                            drawCircle(
                                color = palette[i % palette.size].copy(alpha = (1f - progress * 0.85f).coerceIn(0f, 1f)),
                                radius = (4f + (i % 3) * 2.5f) * density,
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(glass.gold, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                            ),
                            RoundedCornerShape(28.dp)
                        )
                        .padding(24.dp)
                        .clickable(enabled = false) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(glass.gold.copy(alpha = 0.35f), glass.gold.copy(alpha = 0.08f)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (event.badgeTitle != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = glass.gold,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    event.badgeTitle?.let { bt ->
                        Surface(
                            color = glass.gold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = bt,
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.gold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.mutedText,
                        textAlign = TextAlign.Center
                    )

                    if (event.xpEarned > 0) {
                        Text(
                            text = "+${event.xpEarned} XP",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    event.newLevel?.let { lvl ->
                        Text(
                            text = "Reached Level $lvl!",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.emerald
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celebration_continue_btn")
                    ) {
                        Text("Keep Unfolding")
                    }
                }
            }
        }
    }
}
