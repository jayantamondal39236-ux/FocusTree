package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class AccentPalette(
    val id: String,
    val label: String,
    val primary: Color,
    val primarySoft: Color,
    val container: Color,
    val glow: Color,
    val hex: String,
    val hexBg: String,
    val hexBorder: String
)

val AccentPalettes = listOf(
    AccentPalette("Lime", "Lime Forest", LimeBright, LimeSoft, ForestChipBg, Color(0xFF283A12), "#9CFF57", "#EE141B12", "#889CFF57"),
    AccentPalette("Ocean", "Ocean Cyan", Color(0xFF38BDF8), Color(0xFF7DD3FC), Color(0xFF102A3A), Color(0xFF0C2B3D), "#38BDF8", "#EE0E1A24", "#8838BDF8"),
    AccentPalette("Sunset", "Amber Sun", Color(0xFFFFB74D), Color(0xFFFFD54F), Color(0xFF332612), Color(0xFF3B280D), "#FFB74D", "#EE1F180D", "#88FFB74D"),
    AccentPalette("Rose", "Rose Petal", Color(0xFFF472B6), Color(0xFFF9A8D4), Color(0xFF3A1A2B), Color(0xFF3C162B), "#F472B6", "#EE22111B", "#88F472B6"),
    AccentPalette("Violet", "Violet Pulse", Color(0xFFA78BFA), Color(0xFFC4B5FD), Color(0xFF261C3F), Color(0xFF241740), "#A78BFA", "#EE171226", "#88A78BFA")
)

fun accentPaletteFor(id: String): AccentPalette =
    AccentPalettes.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AccentPalettes.first()

val LocalAccentPalette = staticCompositionLocalOf { AccentPalettes.first() }

object ColorTokens {
    val WarmBannerDark = Color(0xFF3E350B)
    val WarmBannerLight = Color(0xFF5D4C10)
    val ForestCardBg = Color(0xFF172213)
    val CreamPaper = Color(0xFFFBF7EE)
    val CreamDot = Color(0xFFD9D1C0)
    val WaterCardBg = Color(0xFFEEF3FC)
    val WaterBlue = Color(0xFF3B9CFF)
    val WaterBlueDeep = Color(0xFF1E78DB)
    val HabitHeaderBg = Color(0xFFCDEFD9)
    val InkDark = Color(0xFF1E2421)
    val InkMuted = Color(0xFF5C6862)
}

val FocusTreeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FocusTreeTheme(
    accentTheme: String = "Lime",
    content: @Composable () -> Unit
) {
    val palette = accentPaletteFor(accentTheme)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = OnWhiteButton,
        primaryContainer = palette.container,
        onPrimaryContainer = palette.primarySoft,
        secondary = FlameGold,
        onSecondary = OnWhiteButton,
        secondaryContainer = ColorTokens.WarmBannerDark,
        onSecondaryContainer = FlameGold,
        tertiary = FreezeBlue,
        onTertiary = OnWhiteButton,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceElevated,
        onSurfaceVariant = TextSecondary,
        outline = ObsidianBorder,
        error = ErrorRed,
        onError = OnWhiteButton
    )
    CompositionLocalProvider(LocalAccentPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusTreeTypography,
            shapes = FocusTreeShapes,
            content = content
        )
    }
}
