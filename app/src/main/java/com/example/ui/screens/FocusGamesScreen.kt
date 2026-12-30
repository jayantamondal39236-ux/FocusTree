package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

private enum class MiniGame(val title: String, val subtitle: String, val icon: ImageVector, val color: Color) {
    STROOP("Stroop Reflex", "Tap the INK color, not the word", Icons.Filled.Palette, Color(0xFFFFB74D)),
    SCHULTE("Schulte 4×4", "Tap 1 → 16 as fast as you can", Icons.Filled.GridView, Color(0xFF38BDF8)),
    MEMORY("Memory Pairs", "Flip & match 6 focus symbols", Icons.Filled.Psychology, Color(0xFFF472B6)),
    BREATH("Box Breathing", "4-4-4-4 calm reset orb", Icons.Filled.Air, Color(0xFF5AE8A8))
}

@Composable
fun FocusGamesScreen(
    hapticsEnabled: Boolean,
    onBack: () -> Unit
) {
    var activeGame by remember { mutableStateOf<MiniGame?>(null) }

    BackHandler {
        if (activeGame != null) activeGame = null else onBack()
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
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (activeGame != null) activeGame = null else onBack() },
                    modifier = Modifier.testTag("games_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = activeGame?.title ?: "Mind Fresh Games",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = activeGame?.subtitle ?: "Quick brain resets for sharper focus",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            AnimatedContent(targetState = activeGame, label = "games_content") { game ->
                when (game) {
                    null -> GamesHubGrid(onSelectGame = { activeGame = it })
                    MiniGame.STROOP -> StroopGame(hapticsEnabled)
                    MiniGame.SCHULTE -> SchulteGridGame(hapticsEnabled)
                    MiniGame.MEMORY -> MemoryPairGame(hapticsEnabled)
                    MiniGame.BREATH -> BoxBreathingGuide()
                }
            }
        }
    }
}

@Composable
private fun GamesHubGrid(onSelectGame: (MiniGame) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniGame.entries.forEach { game ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectGame(game) }
                    .testTag("game_card_${game.name.lowercase()}"),
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, game.color.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(game.color.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(game.icon, contentDescription = game.title, tint = game.color, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = game.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = game.color.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "Play",
                            color = game.color,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class StroopOption(val name: String, val color: Color)

@Composable
private fun StroopGame(hapticsEnabled: Boolean) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val options = remember {
        listOf(
            StroopOption("RED", Color(0xFFEF5350)),
            StroopOption("BLUE", Color(0xFF42A5F5)),
            StroopOption("GREEN", Color(0xFF66BB6A)),
            StroopOption("GOLD", Color(0xFFFFCA28))
        )
    }
    var running by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var wordIndex by remember { mutableIntStateOf(0) }
    var inkIndex by remember { mutableIntStateOf(1) }

    fun nextRound() {
        wordIndex = Random.nextInt(options.size)
        val candidates = options.indices.filter { it != wordIndex }
        inkIndex = candidates.random()
    }

    LaunchedEffect(running) {
        if (running) {
            while (timeLeft > 0) {
                delay(1000L)
                timeLeft--
            }
            running = false
            bestScore = maxOf(bestScore, score)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatChip("Time", "${timeLeft}s", accent)
            StatChip("Score", "$score", Color(0xFFFFCA28))
            StatChip("Best", "$bestScore", Color(0xFF42A5F5))
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = RoundedCornerShape(28.dp),
            color = ObsidianSurface
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (running) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tap the INK color!",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = options[wordIndex].name,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            ),
                            color = options[inkIndex].color
                        )
                        if (combo >= 2) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Combo ×$combo",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (score > 0) "Final Score: $score" else "Ready for a 30s reflex boost?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                score = 0
                                combo = 0
                                timeLeft = 30
                                nextRound()
                                running = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(if (score > 0) "Play Again" else "Start Game", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (running) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { opt ->
                            val optIdx = options.indexOf(opt)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .clickable {
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (optIdx == inkIndex) {
                                            combo++
                                            score += if (combo >= 3) 2 else 1
                                        } else {
                                            combo = 0
                                        }
                                        nextRound()
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = opt.color.copy(alpha = 0.2f),
                                border = BorderStroke(2.dp, opt.color)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = opt.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = opt.color
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchulteGridGame(hapticsEnabled: Boolean) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    var numbers by remember { mutableStateOf((1..16).shuffled()) }
    var nextTarget by remember { mutableIntStateOf(1) }
    var elapsedMs by remember { mutableStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var bestMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(running) {
        if (running) {
            val start = System.currentTimeMillis() - elapsedMs
            while (running) {
                delay(50L)
                elapsedMs = System.currentTimeMillis() - start
            }
        }
    }

    fun restart() {
        numbers = (1..16).shuffled()
        nextTarget = 1
        elapsedMs = 0L
        finished = false
        running = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatChip("Find", if (finished) "Done!" else "$nextTarget", accent)
            StatChip("Time", String.format(Locale.US, "%.1fs", elapsedMs / 1000.0), Color(0xFF38BDF8))
            StatChip("Best", bestMs?.let { String.format(Locale.US, "%.1fs", it / 1000.0) } ?: "—", Color(0xFFFFCA28))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            numbers.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { num ->
                        val cleared = num < nextTarget
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clickable(enabled = !finished) {
                                    if (!running) running = true
                                    if (num == nextTarget) {
                                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (nextTarget == 16) {
                                            running = false
                                            finished = true
                                            bestMs = minOf(bestMs ?: elapsedMs, elapsedMs)
                                        }
                                        nextTarget++
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = if (cleared) accent.copy(alpha = 0.14f) else ObsidianSurface,
                            border = BorderStroke(1.dp, if (cleared) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$num",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (cleared) accent else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { restart() },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton),
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (finished) "Play Again" else "Shuffle Grid", fontWeight = FontWeight.Bold)
        }
    }
}

private data class MemoryCard(val id: Int, val symbolIndex: Int, val icon: ImageVector, val color: Color)

@Composable
private fun MemoryPairGame(hapticsEnabled: Boolean) {
    val haptic = LocalHapticFeedback.current
    val accent = MaterialTheme.colorScheme.primary
    val baseIcons = remember {
        listOf(
            Icons.Filled.Eco to Color(0xFF66BB6A),
            Icons.Filled.LocalFireDepartment to Color(0xFFFF7043),
            Icons.Filled.WaterDrop to Color(0xFF42A5F5),
            Icons.Filled.Bolt to Color(0xFFFFCA28),
            Icons.Filled.MenuBook to Color(0xFFAB47BC),
            Icons.Filled.Star to Color(0xFFF472B6)
        )
    }

    fun buildDeck(): List<MemoryCard> {
        val pairs = baseIcons.flatMapIndexed { idx, (icon, color) ->
            listOf(
                MemoryCard(idx * 2, idx, icon, color),
                MemoryCard(idx * 2 + 1, idx, icon, color)
            )
        }
        return pairs.shuffled()
    }

    var deck by remember { mutableStateOf(buildDeck()) }
    val matchedIds = remember { mutableStateListOf<Int>() }
    val flippedIds = remember { mutableStateListOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }

    LaunchedEffect(flippedIds.size) {
        if (flippedIds.size == 2) {
            checking = true
            moves++
            val first = deck.first { it.id == flippedIds[0] }
            val second = deck.first { it.id == flippedIds[1] }
            if (first.symbolIndex == second.symbolIndex) {
                matchedIds.add(first.id)
                matchedIds.add(second.id)
                flippedIds.clear()
                checking = false
            } else {
                delay(650L)
                flippedIds.clear()
                checking = false
            }
        }
    }

    val allMatched = matchedIds.size == deck.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatChip("Moves", "$moves", accent)
            StatChip("Pairs", "${matchedIds.size / 2}/6", Color(0xFFF472B6))
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            deck.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { card ->
                        val isOpen = card.id in matchedIds || card.id in flippedIds
                        val isMatched = card.id in matchedIds
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clickable(enabled = !checking && !isOpen) {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    flippedIds.add(card.id)
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isOpen) card.color.copy(alpha = if (isMatched) 0.25f else 0.16f) else ObsidianSurface,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (isOpen) card.color else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isOpen) {
                                    Icon(card.icon, contentDescription = null, tint = card.color, modifier = Modifier.size(36.dp))
                                } else {
                                    Text("?", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (allMatched) {
            Text(
                text = "Awesome! Matched all pairs in $moves moves!",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = {
                matchedIds.clear()
                flippedIds.clear()
                moves = 0
                checking = false
                deck = buildDeck()
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton),
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("New Shuffle", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BoxBreathingGuide() {
    val accent = MaterialTheme.colorScheme.primary
    var phaseIndex by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(4) }
    val phases = listOf("Inhale slowly", "Hold gently", "Exhale softly", "Rest & reset")

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            if (countdown > 1) {
                countdown--
            } else {
                countdown = 4
                phaseIndex = (phaseIndex + 1) % phases.size
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "breath_orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .scale(if (phaseIndex == 0 || phaseIndex == 2) pulse else if (phaseIndex == 1) 1.15f else 0.85f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.7f), Color(0xFF1A4035), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = ObsidianSurface.copy(alpha = 0.85f),
                modifier = Modifier.size(124.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$countdown",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = phases[phaseIndex],
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "4s In · 4s Hold · 4s Out · 4s Rest",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurfaceHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}
