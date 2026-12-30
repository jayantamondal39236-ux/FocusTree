package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FocusPreferences
import com.example.ui.theme.AccentPalettes
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val dockStyleOptions = listOf(
    "SPLIT" to "Split",
    "ROUND" to "Round",
    "PILL" to "Pill",
    "GLASS" to "Glass",
    "SQUARE" to "Square"
)

private val bubbleStyleOptions = listOf(
    "PILL" to "Pill",
    "ROUND" to "Round",
    "COMPACT" to "Compact",
    "SQUARE" to "Square"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationSheet(
    preferences: FocusPreferences,
    onSelectAccentTheme: (String) -> Unit,
    onSelectDockStyle: (String) -> Unit,
    onSelectBubbleStyle: (String) -> Unit,
    onToggleStrictYoutube: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = accent)
                    Text(
                        text = "Customization Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // 1. Accent Color Theme
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Accent Theme", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentPalettes.forEach { palette ->
                        val selected = preferences.accentTheme.equals(palette.id, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectAccentTheme(palette.id)
                                }
                                .padding(4.dp)
                                .testTag("theme_swatch_${palette.id.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = OnWhiteButton)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(palette.id, style = MaterialTheme.typography.labelSmall, color = if (selected) palette.primary else TextSecondary)
                        }
                    }
                }
            }

            // 2. Floating Bottom Bar Style
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Floating Bottom Bar Shape", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dockStyleOptions.forEach { (id, label) ->
                        val selected = preferences.dockStyle.equals(id, ignoreCase = true)
                        Surface(
                            shape = when (id) {
                                "ROUND", "PILL" -> RoundedCornerShape(26.dp)
                                "SQUARE" -> RoundedCornerShape(8.dp)
                                else -> RoundedCornerShape(16.dp)
                            },
                            color = if (selected) accent else ObsidianSurfaceHigh,
                            border = BorderStroke(1.dp, if (selected) accent else ObsidianBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDockStyle(id)
                                }
                                .testTag("dock_style_${id.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) OnWhiteButton else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 3. Floating Timer Bubble Style (Overlay over other apps)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Floating Timer Bubble Shape", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bubbleStyleOptions.forEach { (id, label) ->
                        val selected = preferences.bubbleStyle.equals(id, ignoreCase = true)
                        Surface(
                            shape = when (id) {
                                "ROUND" -> CircleShape
                                "SQUARE" -> RoundedCornerShape(8.dp)
                                else -> RoundedCornerShape(24.dp)
                            },
                            color = if (selected) accent else ObsidianSurfaceHigh,
                            border = BorderStroke(1.dp, if (selected) accent else ObsidianBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectBubbleStyle(id)
                                }
                                .testTag("bubble_style_${id.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) OnWhiteButton else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Toggles: Strict YouTube Study Filter + Haptics
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Strict YouTube Study Filter", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Blocks movies, comedy, music & gaming titles", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = preferences.strictYoutubeStudyFilter,
                        onCheckedChange = onToggleStrictYoutube,
                        colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = OnWhiteButton)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Interactive Haptics", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Tactile feedback on glasses, habits & games", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = preferences.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = OnWhiteButton)
                    )
                }
            }

            if (onOpenAiSettings != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiSettings() }
                        .testTag("customize_ai_connection_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hydrogen AI Connection", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = if (preferences.customGeminiApiKey.isNotBlank()) {
                                    "Mode: ${preferences.aiProviderMode} • Personal key saved locally"
                                } else {
                                    "Mode: ${preferences.aiProviderMode} • Tap to add personal key"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
