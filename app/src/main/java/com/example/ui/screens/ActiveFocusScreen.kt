package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.blocker.PermissionHelper
import com.example.data.BlockedAppEntity
import com.example.data.FocusPreferences
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.formatTimerClock
import com.example.ui.theme.FlameGold
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.PinkBadgeBg
import com.example.ui.theme.PinkHeart
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val focusTags = listOf("Untagged", "Study", "Math", "Coding", "Reading", "Revision", "Deep Work")
private val focusThemes = listOf("Aurora", "Forest", "Ocean")
private val musicModes = listOf("Off", "Soft Rain", "Brown Noise", "Deep Hum")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveFocusScreen(
    timerState: TimerUiState,
    preferences: FocusPreferences,
    blockedApps: List<BlockedAppEntity>,
    onTogglePauseResume: () -> Unit,
    onToggleBreak: () -> Unit,
    onSelectTag: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectMusic: (String) -> Unit,
    onToggleSetting: (String, Boolean) -> Unit,
    onOpenAiCoach: (String?) -> Unit,
    onNavigateToBlocks: () -> Unit,
    onOpenBreakGames: (() -> Unit)? = null,
    onEndSession: () -> Unit
) {
    var showFocusSettingsSheet by remember { mutableStateOf(false) }
    var showUltraSettingsSheet by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }
    var showEndDialog by remember { mutableStateOf(false) }
    var showStrictWarning by remember { mutableStateOf(false) }
    var topPillPage by remember { mutableIntStateOf(0) }

    val isStrictLocked = timerState.isStrictSessionActive &&
        timerState.mode != TimerMode.STOPWATCH &&
        timerState.remainingSeconds > 0

    BackHandler {
        if (isStrictLocked) {
            showStrictWarning = true
        } else {
            showEndDialog = true
        }
    }

    val themeDrawable = when (preferences.activeTheme) {
        "Forest" -> R.drawable.img_forest_bg
        "Ocean" -> R.drawable.img_ocean_bg
        else -> R.drawable.img_aurora_bg
    }

    val displaySeconds = when {
        timerState.isBreakMode -> timerState.breakRemainingSeconds
        timerState.mode == TimerMode.STOPWATCH -> timerState.elapsedSeconds
        else -> timerState.remainingSeconds
    }

    val progress = when {
        timerState.isBreakMode -> timerState.breakRemainingSeconds.toFloat() / (5 * 60f)
        timerState.mode == TimerMode.STOPWATCH -> ((timerState.elapsedSeconds % 60) / 60f)
        else -> (timerState.remainingSeconds.toFloat() / timerState.totalSessionSeconds.coerceAtLeast(1).toFloat())
    }.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed atmospheric wallpaper (Aurora / Forest / Ocean)
        val previewPainter = if (LocalInspectionMode.current) painterResource(themeDrawable) else null
        AsyncImage(
            model = themeDrawable,
            contentDescription = "${preferences.activeTheme} focus theme background",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle scrim for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.45f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top pill matching PDF Page 13 ("Focus on your PC" + dots) — interactive free switcher!
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xBB111612),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.clickable {
                        if (topPillPage == 0) {
                            onOpenAiCoach("I'm currently in a ${timerState.plannedFocusMinutes}-minute ${timerState.mode.label} focus session (${timerState.tag}). Give me one short energizing tip to stay locked in!")
                        } else {
                            topPillPage = 0
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (topPillPage == 0) Icons.Filled.AutoAwesome else Icons.Filled.Laptop,
                                contentDescription = null,
                                tint = if (topPillPage == 0) LimeBright else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (topPillPage == 0) "Ask Hydrogen AI" else "All Focus Features Free",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = if (topPillPage == 0) "Quick mid-session study tip" else "${blockedApps.count { it.isBlockedInFocus }} apps shielded • Active",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 1).forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (topPillPage == idx) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                                .clickable { topPillPage = idx }
                        )
                    }
                }
            }

            // Giant circular translucent focus countdown dial matching PDF Page 13
            Box(
                modifier = Modifier.size(268.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 4.dp.toPx()

                    drawCircle(
                        color = Color(0xD80D1B0F),
                        radius = radius,
                        center = center
                    )

                    val stroke = 2.6.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = stroke)
                    )

                    drawArc(
                        color = if (timerState.isBreakMode) FlameGold else Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = stroke + 0.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showTagMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timerState.tag,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Select tag",
                                tint = TextPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showTagMenu,
                            onDismissRequest = { showTagMenu = false },
                            containerColor = ObsidianSurface
                        ) {
                            focusTags.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t, color = TextPrimary) },
                                    onClick = {
                                        onSelectTag(t)
                                        showTagMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (timerState.isBreakMode) "Break" else timerState.mode.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (timerState.isBreakMode) FlameGold else TextPrimary.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = formatTimerClock(displaySeconds),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        modifier = Modifier.testTag("active_timer_text")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clickable(onClick = onToggleBreak)
                            .testTag("take_break_button")
                    ) {
                        Text(
                            text = if (timerState.isBreakMode) "Back to focus" else "Take a break",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                    if (timerState.isBreakMode && onOpenBreakGames != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = LimeBright.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, LimeBright.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable(onClick = onOpenBreakGames)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = LimeBright, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mind Fresh Game", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = LimeBright)
                            }
                        }
                    }
                }
            }

            // Bottom controls matching PDF Page 13: Menu button, golden Lock button, wide Pause pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { showFocusSettingsSheet = true }
                            .testTag("focus_menu_button"),
                        shape = CircleShape,
                        color = Color(0xCC111912),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Music, Themes and Blocked Apps",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { showUltraSettingsSheet = true }
                            .testTag("ultra_tune_button"),
                        shape = CircleShape,
                        color = Color(0xCC142211),
                        border = BorderStroke(1.dp, LimeBright.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Ultra Focus Settings",
                                tint = LimeBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (timerState.isRunning) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clickable { onTogglePauseResume() }
                            .testTag("pause_timer_button"),
                        shape = RoundedCornerShape(30.dp),
                        color = Color(0xCC0D170E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isStrictLocked) "Pause (Strict Locked)" else "Pause",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // In True Strict Mode, End Session is completely locked out until timer hits 00:00!
                        if (!isStrictLocked) {
                            Button(
                                onClick = { showEndDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .testTag("end_session_button"),
                                shape = RoundedCornerShape(30.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xCC1E1717),
                                    contentColor = Color.White
                                )
                            ) {
                                Text("End Session", style = MaterialTheme.typography.titleSmall)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(30.dp),
                                color = Color(0xCC241F12),
                                border = BorderStroke(1.dp, FlameGold.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clickable { showStrictWarning = true }
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = FlameGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Strict Locked", color = FlameGold, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        Button(
                            onClick = onTogglePauseResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .testTag("resume_timer_button"),
                            shape = RoundedCornerShape(30.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LimeBright,
                                contentColor = OnWhiteButton
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet 1: Music / Themes / Blocked Apps (PDF Page 3)
    if (showFocusSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFocusSettingsSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurfaceElevated
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = TextSecondary)
                                Spacer(modifier = Modifier.width(14.dp))
                                Text("Music", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text(preferences.activeMusic, color = LimeBright, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            musicModes.forEach { m ->
                                val selected = preferences.activeMusic == m
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) LimeBright else ObsidianSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { onSelectMusic(m) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = m.replace(" ", "\n"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) OnWhiteButton else TextPrimary,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f), modifier = Modifier.padding(top = 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = TextSecondary)
                                Spacer(modifier = Modifier.width(14.dp))
                                Text("Themes", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text(preferences.activeTheme, color = LimeBright, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            focusThemes.forEach { t ->
                                val selected = preferences.activeTheme == t
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) LimeBright else ObsidianSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { onSelectTheme(t) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = t,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) OnWhiteButton else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f), modifier = Modifier.padding(top = 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showFocusSettingsSheet = false
                                    onNavigateToBlocks()
                                }
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Block, contentDescription = null, tint = TextSecondary)
                                Spacer(modifier = Modifier.width(14.dp))
                                Text("Blocked Apps", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${blockedApps.count { it.isBlockedInFocus }} Apps",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet 2: Ultra Focus Settings (PDF Page 4 — ALL FREE!)
    if (showUltraSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showUltraSettingsSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val ctx = LocalContext.current
                val status = remember(showUltraSettingsSheet) { PermissionHelper.getStatus(ctx) }
                Text(
                    text = "Ultra Focus Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                if (!status.accessibilityGranted || !status.dndAccessGranted) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF282210),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!status.accessibilityGranted) {
                                    PermissionHelper.openAccessibilitySettings(ctx)
                                } else {
                                    PermissionHelper.openDndSettings(ctx)
                                }
                            }
                    ) {
                        Text(
                            text = if (!status.accessibilityGranted) {
                                "Tap to enable Accessibility Blocker so YouTube Study Mode & app blocking work on device."
                            } else {
                                "Tap to grant Do Not Disturb access so Block Notifications really silences alerts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = FlameGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // Strict Mode hidden in Stopwatch mode & cannot be disabled mid-session once active!
                if (timerState.mode != TimerMode.STOPWATCH) {
                    UltraSettingRow(
                        icon = Icons.Filled.Bolt,
                        title = "Strict mode",
                        subtitle = if (isStrictLocked) {
                            "Locked ON until countdown finishes"
                        } else {
                            "Cannot quit early till timer reaches 00:00"
                        },
                        checked = isStrictLocked || preferences.strictMode,
                        onCheckedChange = {
                            if (isStrictLocked) {
                                showStrictWarning = true
                            } else {
                                onToggleSetting("strictMode", it)
                            }
                        }
                    )
                }

                UltraSettingRow(
                    icon = Icons.Filled.SmartDisplay,
                    title = "YouTube Study Mode",
                    subtitle = "Blocks Shorts & Home feed; keeps Search & videos open",
                    highlightChip = "Students' favorite feature",
                    checked = preferences.youtubeStudyMode,
                    onCheckedChange = { onToggleSetting("youtubeStudyMode", it) }
                )

                UltraSettingRow(
                    icon = Icons.Filled.DeleteForever,
                    title = "Uninstall Protection",
                    subtitle = "Blocks uninstalling FocusTree during focus & protection",
                    checked = preferences.uninstallProtection,
                    onCheckedChange = { onToggleSetting("uninstallProtection", it) }
                )

                UltraSettingRow(
                    icon = Icons.Filled.NotificationsOff,
                    title = "Block Notifications",
                    subtitle = "Silence distracting alerts via Do Not Disturb",
                    checked = preferences.blockNotifications,
                    onCheckedChange = { onToggleSetting("blockNotifications", it) }
                )

                UltraSettingRow(
                    icon = Icons.Filled.Home,
                    title = "Block home screen",
                    subtitle = "Returns you smoothly to FocusTree if you leave",
                    checked = preferences.blockHomeScreen,
                    onCheckedChange = { onToggleSetting("blockHomeScreen", it) }
                )
            }
        }
    }

    if (showStrictWarning) {
        AlertDialog(
            onDismissRequest = { showStrictWarning = false },
            containerColor = ObsidianSurface,
            title = { Text("Strict Mode is Locked", color = TextPrimary) },
            text = {
                Text(
                    "You can pause or take a short break, but Strict Mode cannot be turned off or ended until your countdown reaches 00:00 automatically.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showStrictWarning = false },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeBright, contentColor = OnWhiteButton)
                ) {
                    Text("Keep Focusing")
                }
            }
        )
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("End Focus Session?", color = TextPrimary) },
            text = {
                Text(
                    "Your focused time so far will be saved to today's goal and streak.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndDialog = false
                        onEndSession()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LimeBright, contentColor = OnWhiteButton)
                ) {
                    Text("Save & End")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDialog = false }) {
                    Text("Continue", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun UltraSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    highlightChip: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (highlightChip != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PinkBadgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = PinkHeart,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = highlightChip,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFC1DC)
                            )
                        }
                    }
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnWhiteButton,
                    checkedTrackColor = LimeBright,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = ObsidianSurface,
                    uncheckedBorderColor = ObsidianBorder
                )
            )
        }
    }
}
