package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ScheduleEntity
import com.example.ui.MainTab
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale

@Composable
fun SproutAvatar(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Sprout AI coach mascot"
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sprout_bot)
    } else null

    AsyncImage(
        model = R.drawable.img_sprout_bot,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    )
}

@Composable
fun FocusTreeLogoIcon(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.focustree_exact_icon)
    } else null

    AsyncImage(
        model = R.drawable.focustree_exact_icon,
        contentDescription = "FocusTree logo",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    )
}

@Composable
fun FocusTreeTransparentMark(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.focustree_exact_mark)
    } else null

    AsyncImage(
        model = R.drawable.focustree_exact_mark,
        contentDescription = "FocusTree emblem",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun HourglassMark(
    modifier: Modifier = Modifier,
    color: Color = LimeBright,
    size: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.12f)
            lineTo(w * 0.82f, h * 0.12f)
            cubicTo(w * 0.86f, h * 0.28f, w * 0.64f, h * 0.44f, w * 0.56f, h * 0.50f)
            cubicTo(w * 0.64f, h * 0.56f, w * 0.86f, h * 0.72f, w * 0.82f, h * 0.88f)
            lineTo(w * 0.18f, h * 0.88f)
            cubicTo(w * 0.14f, h * 0.72f, w * 0.36f, h * 0.56f, w * 0.44f, h * 0.50f)
            cubicTo(w * 0.36f, h * 0.44f, w * 0.14f, h * 0.28f, w * 0.18f, h * 0.12f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun AppBrandBadge(
    iconKey: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    when (iconKey) {
        "facebook" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF1877F2)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "f",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.56f).sp
            )
        }
        "fb_reels" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF1877F2)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Facebook Reels",
                tint = Color.White,
                modifier = Modifier.size(size * 0.6f)
            )
        }
        "youtube" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = size * 0.66f, height = size * 0.46f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFF0000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "YouTube",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.34f)
                )
            }
        }
        "yt_shorts" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF201616)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = size * 0.48f, height = size * 0.64f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFF1A1A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "YouTube Shorts",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.34f)
                )
            }
        }
        "instagram" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFEDA75),
                            Color(0xFFFA7E1E),
                            Color(0xFFD62976),
                            Color(0xFF962FBF),
                            Color(0xFF4F5BD5)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.56f)
                    .border(2.2.dp, Color.White, RoundedCornerShape(size * 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.24f)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
        "ig_reels" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFC145),
                            Color(0xFFFF5E62),
                            Color(0xFFC13584)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.54f)
                    .border(2.dp, Color.White, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "IG Reels",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.32f)
                )
            }
        }
        "reddit" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFFFF4500)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "r/",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.42f).sp
            )
        }
        "snapchat" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF8E9398)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.5f)
                    .clip(CircleShape)
                    .background(Color(0xFFB5BAC0))
            )
        }
        "x" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF0A0A0A))
                .border(1.dp, Color(0xFF333633), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "𝕏",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.48f).sp
            )
        }
        "whatsapp" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF25D366)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "W",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.46f).sp
            )
        }
        "games" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF2D3548)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.SportsEsports,
                contentDescription = "Games",
                tint = Color(0xFF90CAF9),
                modifier = Modifier.size(size * 0.55f)
            )
        }
        "web" -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF2B2F2B)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = "Websites",
                tint = TextSecondary,
                modifier = Modifier.size(size * 0.56f)
            )
        }
        "focustree" -> FocusTreeLogoIcon(size = size, modifier = modifier)
        else -> Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(ObsidianSurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Smartphone,
                contentDescription = "App",
                tint = LimeBright,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Customizable Floating Bottom Dock supporting 5 visual styles:
 * SPLIT (classic dual pill), ROUND (circular floating buttons), PILL (unified capsule),
 * GLASS (translucent frosted bar), and SQUARE (sleek rounded bento bar).
 */
@Composable
fun FloatingBottomDock(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    dockStyle: String = "SPLIT",
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentContainer = MaterialTheme.colorScheme.primaryContainer
    val normalized = dockStyle.uppercase(Locale.US)

    if (normalized == "SPLIT") {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(66.dp),
                shape = RoundedCornerShape(30.dp),
                color = Color(0xEE141713),
                border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockTabItem("Focus", selectedTab == MainTab.FOCUS, Icons.Filled.Park, Icons.Outlined.Park, "nav_focus", accent, false, { onSelectTab(MainTab.FOCUS) }, Modifier.weight(1f))
                    DockTabItem("Schedule", selectedTab == MainTab.SCHEDULE, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedule", accent, false, { onSelectTab(MainTab.SCHEDULE) }, Modifier.weight(1f))
                    DockTabItem("Groups", selectedTab == MainTab.GROUPS, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_groups", accent, false, { onSelectTab(MainTab.GROUPS) }, Modifier.weight(1f))
                }
            }

            Surface(
                modifier = Modifier
                    .width(86.dp)
                    .height(66.dp),
                shape = RoundedCornerShape(30.dp),
                color = Color(0xEE141713),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (selectedTab == MainTab.BLOCKS) accent.copy(alpha = 0.5f) else ObsidianBorder
                )
            ) {
                DockTabItem("Blocks", selectedTab == MainTab.BLOCKS, Icons.Filled.Block, Icons.Outlined.Block, "nav_blocks", accent, false, { onSelectTab(MainTab.BLOCKS) })
            }
        }
        return
    }

    if (normalized == "ROUND") {
        val items = listOf(
            Triple(MainTab.FOCUS, Icons.Filled.Park to Icons.Outlined.Park, "Focus" to "nav_focus"),
            Triple(MainTab.SCHEDULE, Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth, "Schedule" to "nav_schedule"),
            Triple(MainTab.GROUPS, Icons.Filled.Groups to Icons.Outlined.Groups, "Groups" to "nav_groups"),
            Triple(MainTab.BLOCKS, Icons.Filled.Block to Icons.Outlined.Block, "Blocks" to "nav_blocks")
        )
        Row(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, icons, labelTag) ->
                val isSelected = selectedTab == tab
                Surface(
                    modifier = Modifier
                        .size(if (isSelected) 60.dp else 54.dp)
                        .clickable { onSelectTab(tab) }
                        .testTag(labelTag.second),
                    shape = CircleShape,
                    color = if (isSelected) accent else Color(0xEE161915),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isSelected) accent else ObsidianBorder
                    ),
                    shadowElevation = if (isSelected) 10.dp else 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSelected) icons.first else icons.second,
                            contentDescription = labelTag.first,
                            tint = if (isSelected) Color(0xFF0B0D0A) else TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val shape = when (normalized) {
        "SQUARE" -> RoundedCornerShape(14.dp)
        "GLASS" -> RoundedCornerShape(28.dp)
        else -> RoundedCornerShape(36.dp) // PILL
    }
    val bgColor = when (normalized) {
        "GLASS" -> Color(0x991C221B)
        "SQUARE" -> Color(0xF5111410)
        else -> Color(0xEE151814)
    }
    val borderColor = when (normalized) {
        "GLASS" -> Color.White.copy(alpha = 0.22f)
        "SQUARE" -> accent.copy(alpha = 0.35f)
        else -> ObsidianBorder
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = if (normalized == "SQUARE") 12.dp else 18.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = shape,
            color = bgColor,
            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabItem("Focus", selectedTab == MainTab.FOCUS, Icons.Filled.Park, Icons.Outlined.Park, "nav_focus", accent, normalized == "PILL", { onSelectTab(MainTab.FOCUS) }, Modifier.weight(1f), accentContainer)
                DockTabItem("Schedule", selectedTab == MainTab.SCHEDULE, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedule", accent, normalized == "PILL", { onSelectTab(MainTab.SCHEDULE) }, Modifier.weight(1f), accentContainer)
                DockTabItem("Groups", selectedTab == MainTab.GROUPS, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_groups", accent, normalized == "PILL", { onSelectTab(MainTab.GROUPS) }, Modifier.weight(1f), accentContainer)
                DockTabItem("Blocks", selectedTab == MainTab.BLOCKS, Icons.Filled.Block, Icons.Outlined.Block, "nav_blocks", accent, normalized == "PILL", { onSelectTab(MainTab.BLOCKS) }, Modifier.weight(1f), accentContainer)
            }
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    accent: Color,
    pillHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentContainer: Color = Color.Transparent
) {
    val tint = if (selected) accent else TextPrimary.copy(alpha = 0.85f)
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected && pillHighlight) accentContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

fun formatMinutesCompact(totalMinutes: Int): String {
    val m = totalMinutes.coerceAtLeast(0)
    val hrs = m / 60
    val mins = m % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}

fun formatTimerClock(totalSeconds: Int): String {
    val s = totalSeconds.coerceAtLeast(0)
    val hrs = s / 3600
    val mins = (s % 3600) / 60
    val secs = s % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatTime12h(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%02d:%02d %s", h12, minute, amPm)
}

fun computeStartsInLabel(schedule: ScheduleEntity): String {
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val startMinutes = schedule.startHour * 60 + schedule.startMinute
    val endMinutes = schedule.endHour * 60 + schedule.endMinute
    if (nowMinutes in startMinutes..endMinutes) return "Active now"
    val diff = if (startMinutes > nowMinutes) startMinutes - nowMinutes else (24 * 60 - nowMinutes) + startMinutes
    val hrs = diff / 60
    val mins = diff % 60
    return if (hrs > 0) "Starts in ${hrs}h" else "Starts in ${mins}m"
}

@Composable
fun SoftAmbientGlow(
    color: Color,
    radiusFactor: Float = 0.7f,
    centerYFactor: Float = 0.0f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.32f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * centerYFactor),
                radius = size.maxDimension * radiusFactor
            ),
            radius = size.maxDimension * radiusFactor,
            center = Offset(size.width * 0.5f, size.height * centerYFactor)
        )
    }
}
