package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        barFill = Color(0xCC121722),
        barBorder = ObsidianBorder,
        cardFill = Color(0xD9161D2C),
        cardBorder = ObsidianBorder,
        captureGlowStart = Color(0xFF6C7CFF),
        captureGlowEnd = Color(0xFF22D3EE),
        activePill = Color(0x2E6C7CFF),
        mutedText = ObsidianMuted,
        gold = MilestoneGold,
        emerald = GrowthEmerald,
        coral = SoftCoral,
        isDark = true
    )
}

val UnfoldShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UnfoldTheme(
    themeMode: String = "DARK",
    accentPresetName: String = AccentPreset.INDIGO_CYAN.name,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }
    val preset = AccentPreset.fromName(accentPresetName)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = preset.primaryDark,
            onPrimary = DeepIndigoInk,
            primaryContainer = preset.primaryDark.copy(alpha = 0.22f),
            onPrimaryContainer = ObsidianText,
            secondary = preset.secondaryDark,
            onSecondary = DeepIndigoInk,
            secondaryContainer = preset.secondaryDark.copy(alpha = 0.18f),
            onSecondaryContainer = ObsidianText,
            tertiary = preset.tertiary,
            onTertiary = DeepIndigoInk,
            background = ObsidianBase,
            onBackground = ObsidianText,
            surface = ObsidianSurface,
            onSurface = ObsidianText,
            surfaceVariant = ObsidianElevated,
            onSurfaceVariant = ObsidianMuted,
            surfaceContainerLowest = ObsidianBase,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianElevated,
            surfaceContainerHigh = ObsidianHigh,
            outline = Color(0x3394A3B8),
            outlineVariant = Color(0x1EFFFFFF),
            error = SoftCoral,
            onError = DeepIndigoInk
        )
    } else {
        lightColorScheme(
            primary = preset.primaryLight,
            onPrimary = Color.White,
            primaryContainer = preset.primaryLight.copy(alpha = 0.14f),
            onPrimaryContainer = DaylightText,
            secondary = preset.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = preset.secondaryLight.copy(alpha = 0.14f),
            onSecondaryContainer = DaylightText,
            tertiary = Color(0xFFD97706),
            onTertiary = Color.White,
            background = DaylightBase,
            onBackground = DaylightText,
            surface = DaylightSurface,
            onSurface = DaylightText,
            surfaceVariant = DaylightElevated,
            onSurfaceVariant = DaylightMuted,
            surfaceContainerLowest = DaylightSurface,
            surfaceContainerLow = DaylightBase,
            surfaceContainer = DaylightElevated,
            surfaceContainerHigh = DaylightHigh,
            outline = Color(0x33475569),
            outlineVariant = Color(0x180F172A),
            error = Color(0xFFE11D48),
            onError = Color.White
        )
    }

    val glass = if (isDark) {
        GlassTokens(
            barFill = Color(0xD8141A28),
            barBorder = Color(0x2BFFFFFF),
            cardFill = Color(0xE0131A29),
            cardBorder = Color(0x22FFFFFF),
            captureGlowStart = preset.primaryDark,
            captureGlowEnd = preset.secondaryDark,
            activePill = preset.primaryDark.copy(alpha = 0.24f),
            mutedText = ObsidianMuted,
            gold = MilestoneGold,
            emerald = GrowthEmerald,
            coral = SoftCoral,
            isDark = true
        )
    } else {
        GlassTokens(
            barFill = Color(0xE6FFFFFF),
            barBorder = Color(0x1F0F172A),
            cardFill = Color(0xF2FFFFFF),
            cardBorder = Color(0x1A0F172A),
            captureGlowStart = preset.primaryLight,
            captureGlowEnd = preset.secondaryLight,
            activePill = preset.primaryLight.copy(alpha = 0.16f),
            mutedText = DaylightMuted,
            gold = Color(0xFFD97706),
            emerald = Color(0xFF059669),
            coral = Color(0xFFE11D48),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UnfoldTypography,
            shapes = UnfoldShapes,
            content = content
        )
    }
}
