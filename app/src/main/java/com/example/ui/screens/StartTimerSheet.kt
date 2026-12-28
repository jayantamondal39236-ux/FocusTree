package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockedAppEntity
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.AppBrandBadge
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.FlameGold
import com.example.ui.theme.FlameYellowCard
import com.example.ui.theme.ForestChipBg
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartTimerSheet(
    timerState: TimerUiState,
    blockedApps: List<BlockedAppEntity>,
    onDismiss: () -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectBreaks: (Int) -> Unit,
    onToggleUltraFocus: () -> Unit,
    onOpenBlockedApps: () -> Unit,
    onContinueToStart: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showTimePicker by remember { mutableStateOf(false) }
    var showBreakPicker by remember { mutableStateOf(false) }
    val activeBlocked = blockedApps.filter { it.isBlockedInFocus }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 14.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ObsidianBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            // Segmented mode selector matching PDF Page 11 (Timer | Stopwatch | Pomodoro)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TimerMode.entries.forEach { mode ->
                        val selected = timerState.mode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) ForestChipBg else Color.Transparent)
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) LimeBright else TextPrimary
                                )
                                if (mode == TimerMode.POMODORO) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(FlameGold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Focus time & Break card matching PDF Page 11
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurfaceElevated
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimePicker = !showTimePicker }
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (timerState.mode == TimerMode.STOPWATCH) "Goal reminder" else "Focus time",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${timerState.plannedFocusMinutes} mins",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Pick focus time",
                                tint = TextSecondary
                            )
                        }
                    }

                    if (showTimePicker) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 25, 45, 60, 90).forEach { mins ->
                                val selected = timerState.plannedFocusMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) LimeBright else ObsidianSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            onSelectMinutes(mins)
                                            showTimePicker = false
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${mins}m",
                                            color = if (selected) OnWhiteButton else TextPrimary,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = ObsidianBorder.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBreakPicker = !showBreakPicker }
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Break",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${timerState.plannedBreaks} ${if (timerState.plannedBreaks == 1) "break" else "breaks"}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Pick breaks",
                                tint = TextSecondary
                            )
                        }
                    }

                    if (showBreakPicker) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0, 1, 2, 3).forEach { b ->
                                val selected = timerState.plannedBreaks == b
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) LimeBright else ObsidianSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            onSelectBreaks(b)
                                            showBreakPicker = false
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$b",
                                            color = if (selected) OnWhiteButton else TextPrimary,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Side-by-side cards matching PDF Page 11 (NO PRO badge — Ultra Focus is 100% Free!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                        .clickable(onClick = onOpenBlockedApps)
                        .testTag("sheet_blocked_apps_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = ColorTokens.ForestCardBg,
                    border = BorderStroke(1.dp, LimeBright.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = LimeBright.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Box(modifier = Modifier.height(28.dp)) {
                                activeBlocked.take(3).forEachIndexed { idx, app ->
                                    AppBrandBadge(
                                        iconKey = app.iconKey,
                                        size = 26.dp,
                                        modifier = Modifier.offset(x = (idx * 16).dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF283C1C)
                            ) {
                                Text(
                                    text = "${activeBlocked.size} apps",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LimeBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Blocked apps",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                // Golden Ultra Focus Card — 100% FREE, NO PRO badge!
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                        .clickable(onClick = onToggleUltraFocus)
                        .testTag("sheet_ultra_focus_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = FlameYellowCard,
                    border = if (timerState.ultraFocusEnabled) {
                        BorderStroke(2.5.dp, Color.White)
                    } else null
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Subtle lightning bolt watermark matching PDF Page 11
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val bolt = Path().apply {
                                moveTo(w * 0.72f, 0f)
                                lineTo(w * 0.42f, h * 0.56f)
                                lineTo(w * 0.68f, h * 0.56f)
                                lineTo(w * 0.50f, h)
                                lineTo(w, h * 0.40f)
                                lineTo(w * 0.74f, h * 0.40f)
                                lineTo(w, 0f)
                                close()
                            }
                            drawPath(bolt, color = Color(0xFFE5BC2B).copy(alpha = 0.55f))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = OnWhiteButton.copy(alpha = 0.88f)
                                ) {
                                    Text(
                                        text = if (timerState.ultraFocusEnabled) "ACTIVE" else "FREE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FlameYellowCard,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (timerState.ultraFocusEnabled) Icons.Filled.CheckCircle else Icons.Filled.Bolt,
                                    contentDescription = "Ultra focus status",
                                    tint = OnWhiteButton,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "Ultra focus",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = OnWhiteButton
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Achieve non stop focus",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnWhiteButton.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onContinueToStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("start_sheet_continue_button"),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = OnWhiteButton
                )
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                )
            }
        }
    }
}
