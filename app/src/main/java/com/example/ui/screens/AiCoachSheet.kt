package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessageEntity
import com.example.ui.AiCoachUiState
import com.example.ui.components.SproutAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestChipBg
import com.example.ui.theme.LimeBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnWhiteButton
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val quickPrompts = listOf(
    "Explain FocusTree in Bengali",
    "Make a 4-hour study plan",
    "I can't stop scrolling Reels",
    "How does Pomodoro work?",
    "Ask me a focus quiz"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachSheet(
    messages: List<ChatMessageEntity>,
    aiState: AiCoachUiState,
    isLiveAiAvailable: Boolean = true,
    aiProviderMode: String = "AUTO",
    savedPersonalKey: String = "",
    onSavePersonalKey: (String) -> Unit = {},
    onSelectAiProviderMode: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onClearError: () -> Unit,
    onClearChat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    var lastSentText by remember { mutableStateOf("") }
    var showAiKeyDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val hasPersonalKey = savedPersonalKey.isNotBlank()
    val activeModeLabel = when {
        aiProviderMode == "PERSONAL_KEY" && hasPersonalKey -> "PERSONAL KEY"
        aiProviderMode == "FIREBASE" && isLiveAiAvailable -> "FIREBASE AI"
        isLiveAiAvailable && hasPersonalKey -> "AUTO (DUAL)"
        isLiveAiAvailable -> "FIREBASE AI"
        hasPersonalKey -> "PERSONAL KEY"
        else -> "OFFLINE GUIDE"
    }

    LaunchedEffect(messages.size, aiState) {
        val total = messages.size + if (aiState is AiCoachUiState.Streaming || aiState is AiCoachUiState.Loading) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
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
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SproutAvatar(size = 42.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Hydrogen AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(8.dp), color = ForestChipBg) {
                                Text(
                                    text = activeModeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isLiveAiAvailable || hasPersonalKey) {
                                "English • বাংলা • Online Study Coach"
                            } else {
                                "English • বাংলা • Offline Study Guide"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { showAiKeyDialog = true },
                        modifier = Modifier.testTag("ai_key_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "AI connection settings",
                            tint = if (hasPersonalKey) MaterialTheme.colorScheme.primary else TextSecondary
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClearChat) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat", tint = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
            }

            HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))

            if (!isLiveAiAvailable && !hasPersonalKey) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ForestChipBg.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clickable { showAiKeyDialog = true }
                ) {
                    Text(
                        text = "Offline Guide active — tap the Key icon above to add your own Gemini API key locally (or connect Firebase) for live online chat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && aiState is AiCoachUiState.Idle) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SproutAvatar(size = 86.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Hi! I'm Hydrogen ⚡",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ask me anything in Bengali or English — study plans, Diary prompts, beating Reels/Shorts, or quick exam prep.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        isUser = msg.role == "user",
                        isOfflineGuide = msg.role == "model_offline",
                        text = msg.text
                    )
                }

                if (aiState is AiCoachUiState.Loading) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            SproutAvatar(size = 28.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hydrogen is thinking...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                if (aiState is AiCoachUiState.Streaming) {
                    item {
                        ChatBubble(isUser = false, text = aiState.partialText)
                    }
                }

                if (aiState is AiCoachUiState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ErrorRed.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ErrorRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = aiState.message,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    onClearError()
                                    if (lastSentText.isNotBlank()) onSendMessage(lastSentText)
                                }) {
                                    Text("Retry", color = LimeBright)
                                }
                            }
                        }
                    }
                }
            }

            // Quick suggestion chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { prompt ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceElevated,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                lastSentText = prompt
                                onSendMessage(prompt)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(prompt, style = MaterialTheme.typography.labelMedium, color = LimeBright)
                        }
                    }
                }
            }

            // Message input row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask Hydrogen anything...", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input"),
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LimeBright,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceElevated,
                        unfocusedContainerColor = ObsidianSurfaceElevated,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(LimeBright)
                        .clickable {
                            if (inputText.isNotBlank()) {
                                lastSentText = inputText
                                onSendMessage(inputText)
                                inputText = ""
                            }
                        }
                        .testTag("ai_send_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = OnWhiteButton,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showAiKeyDialog) {
        AiConnectionSettingsDialog(
            isLiveFirebaseAvailable = isLiveAiAvailable,
            aiProviderMode = aiProviderMode,
            savedPersonalKey = savedPersonalKey,
            onSelectMode = onSelectAiProviderMode,
            onSaveKey = onSavePersonalKey,
            onDismiss = { showAiKeyDialog = false }
        )
    }
}

@Composable
fun AiConnectionSettingsDialog(
    isLiveFirebaseAvailable: Boolean,
    aiProviderMode: String,
    savedPersonalKey: String,
    onSelectMode: (String) -> Unit,
    onSaveKey: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var keyDraft by remember(savedPersonalKey) { mutableStateOf(savedPersonalKey) }
    var showKeyText by remember { mutableStateOf(false) }
    var selectedMode by remember(aiProviderMode) { mutableStateOf(aiProviderMode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = accent)
                Text("Hydrogen AI Connection", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Keep both modes ready: Firebase AI Logic (built-in) and your own personal Gemini API key stored only on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Text("AI Mode", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "AUTO" to "Auto",
                        "FIREBASE" to "Firebase",
                        "PERSONAL_KEY" to "My Key"
                    ).forEach { (id, label) ->
                        val active = selectedMode == id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) accent else ObsidianSurfaceHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clickable { selectedMode = id }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) OnWhiteButton else TextPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("Personal Gemini API key (optional)") },
                    placeholder = { Text("Paste a fresh key here") },
                    singleLine = true,
                    visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKeyText = !showKeyText }) {
                            Icon(
                                imageVector = if (showKeyText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showKeyText) "Hide key" else "Show key",
                                tint = TextSecondary
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personal_api_key_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildString {
                            append(if (isLiveFirebaseAvailable) "• Firebase AI: Ready\n" else "• Firebase AI: Not configured in this APK\n")
                            append("• Your key stays private in this phone's local storage — never sent to GitHub or baked into the APK.")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (savedPersonalKey.isNotBlank()) {
                    TextButton(
                        onClick = {
                            keyDraft = ""
                            onSaveKey("")
                            if (selectedMode == "PERSONAL_KEY") selectedMode = "AUTO"
                            onSelectMode(selectedMode)
                        }
                    ) {
                        Text("Clear saved personal key", color = ErrorRed)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveKey(keyDraft)
                    onSelectMode(selectedMode)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnWhiteButton),
                modifier = Modifier.testTag("save_ai_connection_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun ChatBubble(
    isUser: Boolean,
    text: String,
    isOfflineGuide: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            SproutAvatar(size = 28.dp, modifier = Modifier.padding(top = 4.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            if (isOfflineGuide && !isUser) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ForestChipBg,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = "Offline Guide",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = LimeBright,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp
                ),
                color = if (isUser) ForestChipBg else ObsidianSurfaceHigh
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) LimeBright else TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}
