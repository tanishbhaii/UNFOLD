package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HorizonProgressSnapshot
import com.example.data.model.ProgressHorizon
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassTokens

@Composable
fun Progress3DCard(
    snapshot: HorizonProgressSnapshot,
    selectedHorizon: ProgressHorizon,
    onSelectHorizon: (ProgressHorizon) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val c1 = MaterialTheme.colorScheme.primary
    val c2 = MaterialTheme.colorScheme.secondary
    val c3 = MaterialTheme.colorScheme.tertiary

    val p1 by animateFloatAsState(
        targetValue = snapshot.ring1Progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "p1"
    )
    val p2 by animateFloatAsState(
        targetValue = snapshot.ring2Progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = 175f),
        label = "p2"
    )
    val p3 by animateFloatAsState(
        targetValue = snapshot.ring3Progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.8f, stiffness = 155f),
        label = "p3"
    )

    val spinDeg = if (reducedMotion) 0f else {
        rememberInfiniteTransition(label = "unfoldSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Restart),
            label = "deg"
        ).value
    }

    val pulse = if (reducedMotion) 1f else {
        rememberInfiniteTransition(label = "unfoldPulse").animateFloat(
            initialValue = 0.88f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulseVal"
        ).value
    }

    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(glass.cardFill, MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(colors = listOf(c1.copy(alpha = 0.35f), glass.cardBorder, c2.copy(alpha = 0.25f))),
                shape
            )
            .padding(18.dp)
            .testTag("progress_3d_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProgressHorizon.entries.forEach { horizon ->
                val isSelected = horizon == selectedHorizon
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) c1.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(
                            1.dp,
                            if (isSelected) c1.copy(alpha = 0.65f) else Color.Transparent,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectHorizon(horizon) }
                        .testTag("horizon_chip_${horizon.name.lowercase()}")
                ) {
                    Text(
                        text = horizon.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else glass.mutedText,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(144.dp)) {
                    val mid = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c1.copy(alpha = 0.25f * pulse), c2.copy(alpha = 0.08f), Color.Transparent),
                            center = mid,
                            radius = size.minDimension * 0.52f
                        ),
                        radius = size.minDimension * 0.52f,
                        center = mid
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = if (glass.isDark) listOf(Color(0xFF1E2840), Color(0xFF0C111E))
                            else listOf(Color.White, Color(0xFFE3EBF7)),
                            start = Offset(mid.x - 40f, mid.y - 45f),
                            end = Offset(mid.x + 42f, mid.y + 46f)
                        ),
                        radius = size.minDimension * 0.27f,
                        center = mid
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (glass.isDark) 0.14f else 0.7f),
                        radius = size.minDimension * 0.27f,
                        center = mid,
                        style = Stroke(width = 1.5f)
                    )

                    drawDepthArc(10.dp.toPx(), 9.dp.toPx(), p1, c1, glass.isDark, mid)
                    drawDepthArc(24.dp.toPx(), 8.dp.toPx(), p2, c2, glass.isDark, mid)
                    drawDepthArc(37.dp.toPx(), 7.dp.toPx(), p3, c3, glass.isDark, mid)

                    if (!reducedMotion) {
                        rotate(spinDeg, pivot = mid) {
                            drawCircle(
                                color = c2.copy(alpha = 0.9f),
                                radius = 3.dp.toPx(),
                                center = Offset(mid.x, 10.dp.toPx())
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (snapshot.headlinePercent != null) {
                        Text(
                            text = "${snapshot.headlinePercent}%",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = snapshot.horizon.label.uppercase().take(7),
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.mutedText
                        )
                    } else {
                        Text(
                            text = "LVL ${snapshot.level}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = c3
                        )
                        Text(
                            text = "${snapshot.xpEarned} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.mutedText
                        )
                    }
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (snapshot.headlinePercent != null) selectedHorizon.label else "Overall Journey",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = snapshot.primaryLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                )
                Text(
                    text = snapshot.secondaryLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.mutedText
                )
                Spacer(Modifier.height(2.dp))
                val isJourney = selectedHorizon == ProgressHorizon.JOURNEY
                MetricRow(c1, if (isJourney) "Total XP" else "Tasks", if (isJourney) "${snapshot.xpEarned} XP" else "${snapshot.completedCount}/${snapshot.totalCount}")
                MetricRow(c2, if (isJourney) "Milestones" else "Focus", if (isJourney) "${snapshot.milestonesCompleted} done" else "${snapshot.focusMinutes}m")
                MetricRow(c3, if (isJourney) "Badges" else "Habits", if (isJourney) "${snapshot.badgesUnlocked} earned" else "${snapshot.habitRatePercent}%")
            }
        }
    }
}

private fun DrawScope.drawDepthArc(
    inset: Float,
    strokeW: Float,
    progress: Float,
    color: Color,
    isDark: Boolean,
    center: Offset
) {
    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
    val topLeft = Offset(inset, inset)
    drawArc(
        color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.08f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset + 2.5f),
        size = arcSize,
        style = Stroke(width = strokeW)
    )
    drawArc(
        color = color.copy(alpha = 0.16f),
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
    if (progress > 0.005f) {
        drawArc(
            brush = Brush.sweepGradient(
                colors = listOf(color.copy(alpha = 0.72f), color, Color.White.copy(alpha = 0.85f), color),
                center = center
            ),
            startAngle = -90f,
            sweepAngle = progress * 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun MetricRow(dotColor: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(dotColor)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = LocalGlassTokens.current.mutedText,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
