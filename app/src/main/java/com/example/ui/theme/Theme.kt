package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FocusTreeColorScheme = darkColorScheme(
    primary = LimeBright,
    onPrimary = OnWhiteButton,
    primaryContainer = ForestChipBg,
    onPrimaryContainer = LimeSoft,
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

object ColorTokens {
    val WarmBannerDark = androidx.compose.ui.graphics.Color(0xFF3E350B)
    val WarmBannerLight = androidx.compose.ui.graphics.Color(0xFF5D4C10)
    val ForestCardBg = androidx.compose.ui.graphics.Color(0xFF172213)
}

val FocusTreeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FocusTreeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusTreeColorScheme,
        typography = FocusTreeTypography,
        shapes = FocusTreeShapes,
        content = content
    )
}
