package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens

enum class MainDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    PLANNER("planner", "Planner", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    GOALS("goals", "Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    FOCUS("focus", "Focus", Icons.Rounded.Timer, Icons.Outlined.Timer),
    MORE("more", "More", Icons.Rounded.GridView, Icons.Outlined.GridView)
}

@Composable
fun LiquidGlassNavBar(
    current: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val pillShape = RoundedCornerShape(999.dp)

    // Semi-opaque frosted fallback ensures sharp contrast on all API levels while keeping Liquid Glass sheen
    val glassFill = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        glass.barFill
    } else {
        glass.barFill.copy(alpha = if (glass.isDark) 0.94f else 0.96f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(70.dp)
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 14.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.16f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.28f else 0.14f)
                )
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            glassFill.copy(alpha = (glassFill.alpha + 0.04f).coerceAtMost(0.98f)),
                            glassFill
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glass.barBorder.copy(alpha = if (glass.isDark) 0.34f else 0.22f),
                            glass.barBorder.copy(alpha = if (glass.isDark) 0.12f else 0.08f)
                        )
                    ),
                    shape = pillShape
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainDestination.entries.forEach { dest ->
                val selected = dest == current
                val iconTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else glass.mutedText,
                    label = "navTint"
                )
                val indicatorHeight by animateDpAsState(
                    targetValue = if (selected) 48.dp else 44.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pillH"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (selected) glass.activePill else Color.Transparent,
                    label = "pillBg"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(indicatorHeight)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true)
                        ) { onSelect(dest) }
                        .testTag("nav_${dest.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AdaptiveSideRail(
    current: MainDestination,
    onSelect: (MainDestination) -> Unit,
    onQuickAdd: () -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            FloatingActionButton(
                onClick = onQuickAdd,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .testTag("rail_quick_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Quick Add")
            }
        }
    ) {
        MainDestination.entries.forEach { dest ->
            val selected = dest == current
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = { Text(dest.label, maxLines = 1) },
                modifier = Modifier.testTag("rail_${dest.route}")
            )
        }
    }
}
