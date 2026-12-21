package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Obsidian Dark Foundation Tokens
val ObsidianBase = Color(0xFF0A0D14)
val ObsidianSurface = Color(0xFF121722)
val ObsidianElevated = Color(0xFF1A2233)
val ObsidianHigh = Color(0xFF232D42)
val ObsidianText = Color(0xFFF3F6FC)
val ObsidianMuted = Color(0xFF8E99AF)
val ObsidianBorder = Color(0x26FFFFFF)

// Daylight Light Foundation Tokens
val DaylightBase = Color(0xFFF5F7FC)
val DaylightSurface = Color(0xFFFFFFFF)
val DaylightElevated = Color(0xFFEDF1F9)
val DaylightHigh = Color(0xFFE1E8F5)
val DaylightText = Color(0xFF0F172A)
val DaylightMuted = Color(0xFF5B667D)
val DaylightBorder = Color(0x1A0F172A)

// Semantic Accents
val MilestoneGold = Color(0xFFF59E0B)
val GrowthEmerald = Color(0xFF34D399)
val SoftCoral = Color(0xFFFB7185)
val DeepIndigoInk = Color(0xFF090D1A)

enum class AccentPreset(
    val displayName: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
    val tertiary: Color
) {
    INDIGO_CYAN(
        displayName = "Indigo & Cyan",
        primaryDark = Color(0xFF6C7CFF),
        secondaryDark = Color(0xFF22D3EE),
        primaryLight = Color(0xFF4F5CEB),
        secondaryLight = Color(0xFF0891B2),
        tertiary = MilestoneGold
    ),
    EMERALD_SAGE(
        displayName = "Emerald & Sage",
        primaryDark = Color(0xFF34D399),
        secondaryDark = Color(0xFF5EEAD4),
        primaryLight = Color(0xFF059669),
        secondaryLight = Color(0xFF0D9488),
        tertiary = MilestoneGold
    ),
    AMBER_SLATE(
        displayName = "Amber & Gold",
        primaryDark = Color(0xFFFBBF24),
        secondaryDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFFD97706),
        secondaryLight = Color(0xFF0284C7),
        tertiary = GrowthEmerald
    ),
    VIOLET_TEAL(
        displayName = "Violet & Teal",
        primaryDark = Color(0xFFA78BFA),
        secondaryDark = Color(0xFF2DD4BF),
        primaryLight = Color(0xFF7C3AED),
        secondaryLight = Color(0xFF0F766E),
        tertiary = MilestoneGold
    );

    companion object {
        fun fromName(raw: String?): AccentPreset =
            entries.firstOrNull { it.name == raw } ?: INDIGO_CYAN
    }
}

@Immutable
data class GlassTokens(
    val barFill: Color,
    val barBorder: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val captureGlowStart: Color,
    val captureGlowEnd: Color,
    val activePill: Color,
    val mutedText: Color,
    val gold: Color,
    val emerald: Color,
    val coral: Color,
    val isDark: Boolean
)
