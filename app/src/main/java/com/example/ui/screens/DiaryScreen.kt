package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.DiaryEntryEntity
import com.example.ui.components.formatDurationExact
import com.example.ui.theme.ColorTokens
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val diaryStamps = listOf(
    "LOCKED IN",
    "DEEP WORK",
    "EXAM READY",
    "STREAK FIRE",
    "100% FOCUS",
    "WATER GOAL"
)

private val diaryMoods = listOf("Focused", "Energized", "Calm", "Proud", "Tired")
private val diaryFilters = listOf("All", "Pinned", "Pics", "Notes")

private fun stampColorFor(stamp: String): Color = when (stamp) {
    "LOCKED IN" -> Color(0xFFD93025)
    "DEEP WORK" -> Color(0xFF1565C0)
    "EXAM READY" -> Color(0xFF2E7D32)
    "STREAK FIRE" -> Color(0xFFE65100)
    "100% FOCUS" -> Color(0xFF6A1B9A)
    else -> Color(0xFF00838F)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    entries: List<DiaryEntryEntity>,
    hapticsEnabled: Boolean,
    initialFocusMinutes: Int = 0,
    initialFocusSeconds: Int = 0,
    initialStreakDay: Int = 0,
    openComposerImmediately: Boolean = false,
    autoLaunchCamera: Boolean = false,
    onSaveEntry: (title: String, note: String, photoUri: String, stamp: String, mood: String, focusMinutes: Int, focusSeconds: Int, streakDay: Int, isPinned: Boolean) -> Unit,
    onTogglePin: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    var activeFilter by remember { mutableStateOf("All") }
    var showComposer by remember(openComposerImmediately) { mutableStateOf(openComposerImmediately) }
    var autoLaunchPending by remember(autoLaunchCamera) { mutableStateOf(autoLaunchCamera) }
    var deleteTarget by remember { mutableStateOf<DiaryEntryEntity?>(null) }

    val filtered = remember(entries, activeFilter) {
        when (activeFilter) {
            "Pinned" -> entries.filter { it.isPinned }
            "Pics" -> entries.filter { it.photoUri.isNotBlank() }
            "Notes" -> entries.filter { it.photoUri.isBlank() }
            else -> entries
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("diary_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text(
                            text = "Focus Diary",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "${entries.size} memories · ${entries.count { it.isPinned }} pinned · local",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showComposer = true }
                        .testTag("diary_new_top_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "New diary entry", tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Snap", color = accent, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                diaryFilters.forEach { f ->
                    val selected = f == activeFilter
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) accent else ObsidianSurface,
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { activeFilter = f }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = f,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) OnWhiteButton else TextPrimary
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ColorTokens.CreamPaper,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = ColorTokens.InkDark,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Pin your first session!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ColorTokens.InkDark
                            )
                            Text(
                                text = "Take a study photo after a session, stamp it with LOCKED IN or DEEP WORK, and pin it right onto your diary page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ColorTokens.InkMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { showComposer = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ColorTokens.InkDark, contentColor = ColorTokens.CreamPaper),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Memory")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        PolaroidDiaryCard(
                            entry = entry,
                            onTogglePin = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePin(entry)
                            },
                            onDelete = { deleteTarget = entry }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showComposer = true },
            containerColor = accent,
            contentColor = OnWhiteButton,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp)
                .testTag("diary_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Diary Memory")
        }
    }

    if (showComposer) {
        DiaryComposerSheet(
            initialFocusMinutes = initialFocusMinutes,
            initialFocusSeconds = initialFocusSeconds.coerceAtLeast(initialFocusMinutes * 60),
            initialStreakDay = initialStreakDay,
            autoLaunchCamera = autoLaunchPending,
            onDismiss = {
                autoLaunchPending = false
                showComposer = false
            },
            onSave = { title, note, photoUri, stamp, mood, mins, secs, streakDay, pinned ->
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaveEntry(title, note, photoUri, stamp, mood, mins, secs, streakDay, pinned)
                autoLaunchPending = false
                showComposer = false
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ObsidianSurface,
            title = { Text("Delete diary memory?", color = TextPrimary) },
            text = { Text("Remove \"${target.title}\" from your local diary?", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025), contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PolaroidDiaryCard(
    entry: DiaryEntryEntity,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val stampColor = stampColorFor(entry.stamp)
    val dateLabel = remember(entry.timestamp) {
        SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val sessionSeconds = if (entry.focusSeconds > 0) entry.focusSeconds else entry.focusMinutes * 60
    val durationBadge = remember(sessionSeconds) {
        if (sessionSeconds > 0) formatDurationExact(sessionSeconds) else ""
    }
    val tilt = remember(entry.id) { if (entry.id % 2L == 0L) -1.2f else 1.2f }
    val enterScale = remember(entry.id) { Animatable(0.92f) }
    val enterAlpha = remember(entry.id) { Animatable(0f) }
    val stampScale = remember(entry.id) { Animatable(1.55f) }
    LaunchedEffect(entry.id) {
        enterAlpha.animateTo(1f, tween(280))
        enterScale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
        stampScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enterAlpha.value
                scaleX = enterScale.value
                scaleY = enterScale.value
                rotationZ = tilt
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = ColorTokens.CreamPaper,
            border = BorderStroke(
                width = if (entry.isPinned) 2.dp else 1.dp,
                color = if (entry.isPinned) stampColor.copy(alpha = 0.65f) else Color(0xFFE5DAC4)
            )
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Dotted paper texture
                Canvas(modifier = Modifier.matchParentSize()) {
                    val step = 18.dp.toPx()
                    var y = 14.dp.toPx()
                    while (y < size.height) {
                        var x = 14.dp.toPx()
                        while (x < size.width) {
                            drawCircle(ColorTokens.CreamDot.copy(alpha = 0.5f), 1.dp.toPx(), Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row: Pushpin + Mood + Date + Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (entry.isPinned) Color(0xFFD93025) else Color(0xFFEAE1CF),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(onClick = onTogglePin)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (entry.isPinned) "Unpin" else "Pin to top",
                                        tint = if (entry.isPinned) Color.White else ColorTokens.InkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ColorTokens.InkMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = entry.mood,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ColorTokens.InkDark
                                    )
                                    if (durationBadge.isNotBlank()) {
                                        Text(
                                            text = "· $durationBadge",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF2E7D32)
                                        )
                                    }
                                    if (entry.streakDayAtSave > 0) {
                                        Text(
                                            text = "· Day ${entry.streakDayAtSave}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFE65100)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = Color(0xFF9E9484), modifier = Modifier.size(18.dp))
                        }
                    }

                    // Polaroid photo frame with live date/time/duration/day stamp + rotated ink seal
                    if (entry.photoUri.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(4.dp, Color.White, RoundedCornerShape(12.dp))
                                .background(Color(0xFFECE4D2))
                        ) {
                            AsyncImage(
                                model = Uri.parse(entry.photoUri),
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Bottom-left photo timestamp & session stamp bar
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                val stampLine = buildString {
                                    append(dateLabel)
                                    if (durationBadge.isNotBlank()) append("  ·  $durationBadge")
                                    if (entry.streakDayAtSave > 0) append("  ·  Day ${entry.streakDayAtSave}")
                                }
                                Text(
                                    text = stampLine,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            InkStampSeal(
                                label = entry.stamp,
                                color = stampColor,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .graphicsLayer {
                                        scaleX = stampScale.value
                                        scaleY = stampScale.value
                                        rotationZ = 10f
                                    }
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            InkStampSeal(
                                label = entry.stamp,
                                color = stampColor,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .rotate(-6f)
                            )
                        }
                    }

                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ColorTokens.InkDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.note.isNotBlank()) {
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ColorTokens.InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InkStampSeal(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = ColorTokens.CreamPaper.copy(alpha = 0.88f),
        border = BorderStroke(2.dp, color)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                fontSize = 11.sp
            ),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryComposerSheet(
    initialFocusMinutes: Int,
    initialFocusSeconds: Int,
    initialStreakDay: Int,
    autoLaunchCamera: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, note: String, photoUri: String, stamp: String, mood: String, focusMinutes: Int, focusSeconds: Int, streakDay: Int, isPinned: Boolean) -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val durationDisplay = remember(initialFocusSeconds) {
        if (initialFocusSeconds > 0) formatDurationExact(initialFocusSeconds) else ""
    }
    val nowStampLabel = remember {
        SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault()).format(Date())
    }

    var title by remember {
        mutableStateOf(
            when {
                durationDisplay.isNotBlank() && initialStreakDay > 0 -> "Day $initialStreakDay · $durationDisplay focus"
                durationDisplay.isNotBlank() -> "$durationDisplay focus session"
                else -> ""
            }
        )
    }
    var note by remember { mutableStateOf("") }
    var focusMins by remember { mutableIntStateOf(initialFocusMinutes) }
    var focusSecs by remember { mutableIntStateOf(initialFocusSeconds) }
    var selectedStamp by remember { mutableStateOf(diaryStamps.first()) }
    var selectedMood by remember { mutableStateOf(diaryMoods.first()) }
    var isPinned by remember { mutableStateOf(true) }
    var savedPhotoUri by remember { mutableStateOf("") }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var didAutoLaunch by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            savedPhotoUri = Uri.fromFile(file).toString()
        }
    }

    fun launchCameraNow() {
        runCatching {
            val photoDir = File(context.filesDir, "diary_photos").apply { mkdirs() }
            val file = File(photoDir, "diary_${System.currentTimeMillis()}.jpg")
            pendingCameraFile = file
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            cameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Camera unavailable — pick a photo from Gallery instead.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            Toast.makeText(context, "Camera permission denied. You can choose a photo from Gallery.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestCameraAndCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraNow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera && !didAutoLaunch && savedPhotoUri.isBlank()) {
            didAutoLaunch = true
            requestCameraAndCapture()
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val copied = copyPickedImageToInternal(context, uri)
            savedPhotoUri = copied?.let { Uri.fromFile(it).toString() } ?: uri.toString()
        }
    }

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Pin Diary Memory",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = buildString {
                            append(nowStampLabel)
                            if (durationDisplay.isNotBlank()) append(" · $durationDisplay")
                            if (initialStreakDay > 0) append(" · Day $initialStreakDay")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }

            // Photo buttons (runtime CAMERA permission + zero-permission Photo Picker!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { requestCameraAndCapture() },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo", color = accent)
                }
                OutlinedButton(
                    onClick = {
                        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery", color = TextPrimary)
                }
            }

            // Live Photo + Timestamp + Duration + Day Streak + Stamp Preview
            if (savedPhotoUri.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, ColorTokens.CreamPaper, RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = Uri.parse(savedPhotoUri),
                        contentDescription = "Diary preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        val stampLine = buildString {
                            append(nowStampLabel)
                            if (durationDisplay.isNotBlank()) append("  ·  $durationDisplay")
                            if (initialStreakDay > 0) append("  ·  Day $initialStreakDay")
                        }
                        Text(
                            text = stampLine,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    InkStampSeal(
                        label = selectedStamp,
                        color = stampColorFor(selectedStamp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .rotate(10f)
                    )
                }
            }

            Text("Choose Stamp Seal", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                diaryStamps.forEach { stamp ->
                    val selected = stamp == selectedStamp
                    val sColor = stampColorFor(stamp)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) sColor else ObsidianSurfaceHigh,
                        border = BorderStroke(1.5.dp, sColor),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { selectedStamp = stamp }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = stamp,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (selected) Color.White else sColor
                            )
                        }
                    }
                }
            }

            Text("Mood", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                diaryMoods.forEach { m ->
                    val selected = m == selectedMood
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent else ObsidianSurfaceHigh,
                        modifier = Modifier
                            .height(38.dp)
                            .clickable { selectedMood = m }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = m,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) OnWhiteButton else TextPrimary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (e.g., Finished Physics Ch.3)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Reflection / note") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = Color(0xFFD93025), modifier = Modifier.size(18.dp))
                    Text("Pin to top of Diary", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = isPinned,
                    onCheckedChange = { isPinned = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = OnWhiteButton)
                )
            }

            Button(
                onClick = {
                    onSave(title, note, savedPhotoUri, selectedStamp, selectedMood, focusMins, focusSecs, initialStreakDay, isPinned)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("diary_save_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton)
            ) {
                Text("Pin & Save Memory", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

private fun copyPickedImageToInternal(context: Context, uri: Uri): File? {
    return runCatching {
        val dir = File(context.filesDir, "diary_photos").apply { mkdirs() }
        val target = File(dir, "pick_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        if (target.exists() && target.length() > 0L) target else null
    }.getOrNull()
}
