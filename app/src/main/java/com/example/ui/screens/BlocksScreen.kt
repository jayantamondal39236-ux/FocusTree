package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.blocker.PermissionHelper
import com.example.data.BlockedAppEntity
import com.example.data.FocusPreferences
import com.example.data.UsageStatsHelper
import com.example.ui.components.AppBrandBadge
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.ForestChipBg
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BlocksScreen(
    preferences: FocusPreferences,
    blockedApps: List<BlockedAppEntity>,
    onToggleAppLimit: (BlockedAppEntity) -> Unit,
    onAddCustomApp: (name: String, limitMinutes: Int, category: String) -> Unit,
    onToggleSetting: (String, Boolean) -> Unit,
    onOpenHelp: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAddAppDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var permStatus by remember { mutableStateOf(PermissionHelper.getStatus(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = PermissionHelper.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Blocks",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurfaceElevated,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onOpenHelp)
                            .testTag("blocks_help_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubbleOutline,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Help", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                // Real Android Protection Permissions status card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF141E11),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = LimeBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Real Blocking Permissions",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (permStatus.accessibilityGranted && permStatus.usageAccessGranted) {
                                        "All core blockers active on your phone"
                                    } else {
                                        "Enable below so app limits, Shorts & Reels blocking really work"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        PermissionActionRow(
                            title = "FocusTree Blocker (Accessibility)",
                            subtitle = "Blocks distracting apps, Shorts, Reels & Study Mode",
                            granted = permStatus.accessibilityGranted,
                            onEnableClick = { showAccessibilityDisclosure = true }
                        )
                        PermissionActionRow(
                            title = "Usage Access",
                            subtitle = "Live screen time & daily app limits",
                            granted = permStatus.usageAccessGranted,
                            onEnableClick = { UsageStatsHelper.openUsageAccessSettings(context) }
                        )
                        PermissionActionRow(
                            title = "Do Not Disturb Access",
                            subtitle = "Silences notifications during focus sessions",
                            granted = permStatus.dndAccessGranted,
                            onEnableClick = { PermissionHelper.openDndSettings(context) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "App Limits",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showAddAppDialog = true }
                            .padding(horizontal = 8.dp)
                            .testTag("blocks_add_app_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add App",
                            tint = LimeBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add App",
                            color = LimeBright,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // App Limit dashed cards matching PDF Page 8
            items(blockedApps.filter { it.isLimitEnabled || it.id == "fb" || it.id == "yt" }, key = { it.id }) { app ->
                DashedAppLimitCard(
                    app = app,
                    onToggle = { onToggleAppLimit(app) }
                )
            }

            // Block Shorts section — NO PRO badge! 100% Free!
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Block Shorts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ForestChipBg
                    ) {
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LimeBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                BlockToggleCard(
                    iconKey = "yt_shorts",
                    title = "YouTube Shorts",
                    subtitle = "Hide distracting vertical feed",
                    isEnabled = preferences.blockYoutubeShorts,
                    onToggle = { onToggleSetting("blockYoutubeShorts", !preferences.blockYoutubeShorts) }
                )
            }
            item {
                BlockToggleCard(
                    iconKey = "ig_reels",
                    title = "IG Reels",
                    subtitle = "Block endless Instagram scrolling",
                    isEnabled = preferences.blockIgReels,
                    onToggle = { onToggleSetting("blockIgReels", !preferences.blockIgReels) }
                )
            }
            item {
                BlockToggleCard(
                    iconKey = "fb_reels",
                    title = "Facebook Reels",
                    subtitle = "Keep Facebook strictly light",
                    isEnabled = preferences.blockFbReels,
                    onToggle = { onToggleSetting("blockFbReels", !preferences.blockFbReels) }
                )
            }

            // Other blocks section — NO PRO badge! 100% Free!
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Other blocks",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                BlockToggleCard(
                    iconKey = "web",
                    title = "Block Websites",
                    subtitle = "Filter social media & distracting sites",
                    isEnabled = preferences.blockWebsites,
                    onToggle = { onToggleSetting("blockWebsites", !preferences.blockWebsites) }
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.FilterAlt, contentDescription = null, tint = LimeBright)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keyword Shield", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Block custom distracting topics", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        AddTogglePill(
                            enabled = preferences.blockKeywords,
                            onClick = { onToggleSetting("blockKeywords", !preferences.blockKeywords) }
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianSurfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = LimeBright)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus Lock", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Prevent changing limits mid-session", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        AddTogglePill(
                            enabled = preferences.focusLock,
                            onClick = { onToggleSetting("focusLock", !preferences.focusLock) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }

    if (showAddAppDialog) {
        var nameInput by remember { mutableStateOf("") }
        var limitMinutes by remember { mutableIntStateOf(30) }
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Add App Limit", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("App name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Daily limit: ${formatMinutesCompact(limitMinutes)}", color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { m ->
                            val sel = limitMinutes == m
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) LimeBright else ObsidianSurfaceHigh,
                                modifier = Modifier.clickable { limitMinutes = m }
                            ) {
                                Text(
                                    "${m}m",
                                    color = if (sel) OnWhiteButton else TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.isNotBlank()) {
                            onAddCustomApp(nameInput, limitMinutes, "Distracting")
                            showAddAppDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeBright, contentColor = OnWhiteButton)
                ) {
                    Text("Add Limit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAppDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false },
            containerColor = ObsidianSurface,
            title = { Text("Enable FocusTree Blocker", color = TextPrimary) },
            text = {
                Text(
                    "FocusTree uses Android's Accessibility Service only to detect when you open a blocked app, YouTube Shorts, Instagram/Facebook Reels, or distracting social sites, and return you to study.\n\nFocusTree never reads passwords, messages, or personal data.\n\nNext screen: tap Installed/Downloaded apps → FocusTree Blocker → Turn ON.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibilityDisclosure = false
                        PermissionHelper.openAccessibilitySettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeBright, contentColor = OnWhiteButton)
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityDisclosure = false }) {
                    Text("Not now", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onEnableClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Shield,
                contentDescription = null,
                tint = if (granted) LimeBright else Color(0xFFFFB74D),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (granted) ForestChipBg else LimeBright,
                modifier = Modifier
                    .height(48.dp)
                    .clickable(enabled = !granted, onClick = onEnableClick)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = if (granted) "Active" else "Enable",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (granted) LimeBright else OnWhiteButton
                    )
                }
            }
        }
    }
}

@Composable
private fun DashedAppLimitCard(
    app: BlockedAppEntity,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianBg)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = if (app.isLimitEnabled) LimeBright.copy(alpha = 0.45f) else ObsidianBorder,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppBrandBadge(iconKey = app.iconKey, size = 44.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${formatMinutesCompact(app.dailyLimitMinutes)} Limit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            AddTogglePill(enabled = app.isLimitEnabled, onClick = onToggle)
        }
    }
}

@Composable
private fun BlockToggleCard(
    iconKey: String,
    title: String,
    subtitle: String,
    isEnabled: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppBrandBadge(iconKey = iconKey, size = 44.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            AddTogglePill(enabled = isEnabled, onClick = onToggle)
        }
    }
}

@Composable
private fun AddTogglePill(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (enabled) ForestChipBg else ObsidianSurfaceHigh,
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (enabled) Icons.Filled.Check else Icons.Filled.Add,
                contentDescription = if (enabled) "Active" else "Add",
                tint = if (enabled) LimeBright else TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (enabled) "Active" else "Add",
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) LimeBright else TextPrimary
            )
        }
    }
}
