package com.mistrialog.fieldsofmistria.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.mistrialog.fieldsofmistria.data.remote.CaldarusChatClient
import com.mistrialog.fieldsofmistria.data.remote.PreparedChatImage
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.CaldarusChatUiState
import com.mistrialog.fieldsofmistria.ui.viewmodel.ChatMessage
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class StarterPrompt(
    val chipLabel: String,
    val prompt: String,
)

private val STARTER_PROMPTS = listOf(
    StarterPrompt(
        "✨ Today's plan",
        "Based on my current save date and missing items, what should I prioritize today?",
    ),
    StarterPrompt(
        "⏳ Missable this season",
        "What seasonal fish, bugs, or seal items am I about to miss before this season ends?",
    ),
    StarterPrompt(
        "🎁 Gift matcher",
        "Who hasn't been gifted today and what are their easiest loved gifts?",
    ),
    StarterPrompt(
        "🌱 Best crops now",
        "What are the most profitable crops I can still plant today and harvest before the season ends?",
    ),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaldarusChatSheet(
    farmName: String,
    dateLabel: String,
    chatState: CaldarusChatUiState,
    hasApiKey: Boolean,
    autoStartVoice: Boolean = false,
    onVoiceAutoStarted: () -> Unit = {},
    onSaveApiKey: (String) -> Unit,
    onDismiss: () -> Unit,
    onSendMessage: (String, PreparedChatImage?) -> Unit,
    onClearChat: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var stagedImage by remember { mutableStateOf<PreparedChatImage?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showKeyEditor by rememberSaveable { mutableStateOf(false) }
    var keyDraft by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var autoSpeakReplies by rememberSaveable { mutableStateOf(false) }
    var lastSpokenMsgId by remember { mutableLongStateOf(-1L) }

    // Built-in Android TextToSpeech for hands-free spoken replies
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsEngine = null
            ttsReady = false
        }
    }

    fun speakText(rawText: String) {
        if (!ttsReady) return
        val clean = rawText
            .replace("**", "")
            .replace("*", "")
            .replace("#", "")
            .replace("•", ",")
            .trim()
        if (clean.isNotEmpty()) {
            ttsEngine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "caldarus_reply")
        }
    }

    fun subtleTick() {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(flag)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                voiceNotice = null
                if (hasApiKey) {
                    subtleTick()
                    val img = stagedImage
                    stagedImage = null
                    inputText = ""
                    onSendMessage(spoken, img)
                } else {
                    inputText = spoken
                    showKeyEditor = true
                }
            }
        }
    }

    fun launchVoiceInput() {
        if (chatState.isStreaming) return
        ttsEngine?.stop()
        voiceNotice = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Caldarus…")
        }
        runCatching {
            subtleTick()
            voiceLauncher.launch(intent)
        }.onFailure {
            voiceNotice = "Speech recognition isn't installed on this device."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                stagedImage = CaldarusChatClient.prepareImage(context, uri)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                stagedImage = CaldarusChatClient.prepareImage(context, uri)
            }
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "caldarus_camera").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    fun submitCurrent() {
        if (chatState.isStreaming || !hasApiKey) return
        val text = inputText.trim()
        val img = stagedImage
        if (text.isEmpty() && img == null) return
        subtleTick()
        ttsEngine?.stop()
        inputText = ""
        stagedImage = null
        onSendMessage(text, img)
    }

    // Trigger immediate voice dictation when launched from any tab's floating Mic button
    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice) {
            onVoiceAutoStarted()
            if (hasApiKey) {
                launchVoiceInput()
            } else {
                showKeyEditor = true
            }
        }
    }

    // Auto-scroll as tokens stream in
    LaunchedEffect(chatState.messages.size, chatState.messages.lastOrNull()?.text?.length) {
        if (chatState.messages.isNotEmpty()) {
            listState.animateScrollToItem(chatState.messages.lastIndex)
        }
    }

    // Optional hands-free spoken replies when autoSpeakReplies is enabled
    val lastMsg = chatState.messages.lastOrNull()
    LaunchedEffect(lastMsg?.id, lastMsg?.isStreaming, autoSpeakReplies) {
        if (autoSpeakReplies &&
            lastMsg != null &&
            !lastMsg.isUser &&
            !lastMsg.isStreaming &&
            !lastMsg.isError &&
            lastMsg.text.isNotBlank() &&
            lastMsg.id != lastSpokenMsgId
        ) {
            lastSpokenMsgId = lastMsg.id
            speakText(lastMsg.text)
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            ttsEngine?.stop()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = scheme.surfaceContainerHigh,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VillagerAvatarBadge(
                    name = "Caldarus",
                    villagerId = "caldarus",
                    accentHex = "#2ea86f",
                    size = 42.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Ask Caldarus",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = scheme.primaryContainer,
                        ) {
                            Text(
                                text = "Gemini",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "$dateLabel • $farmName",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        autoSpeakReplies = !autoSpeakReplies
                        if (!autoSpeakReplies) ttsEngine?.stop()
                        subtleTick()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (autoSpeakReplies) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = if (autoSpeakReplies) "Mute spoken replies" else "Read replies aloud",
                        tint = if (autoSpeakReplies) scheme.primary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = { showKeyEditor = !showKeyEditor },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "Manage Gemini API key",
                        tint = if (hasApiKey) scheme.primary else scheme.tertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (chatState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            ttsEngine?.stop()
                            onClearChat()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "New conversation",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        ttsEngine?.stop()
                        onDismiss()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close chat",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Inline API key setup card when missing or when user taps the Key icon
            if (!hasApiKey || showKeyEditor) {
                GlassCard(
                    elevated = true,
                    cornerRadius = 18.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (hasApiKey) "Update Gemini API Key" else "Connect Your Gemini API Key",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "Stored only on your phone (local DataStore) and sent over HTTPS per chat request. Get a free key at aistudio.google.com/apikey.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = keyDraft,
                            onValueChange = { keyDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text("Paste Gemini API key…") },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (hasApiKey) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveApiKey("")
                                        keyDraft = ""
                                        showKeyEditor = false
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Clear Key")
                                }
                            }
                            Button(
                                onClick = {
                                    if (keyDraft.isNotBlank()) {
                                        subtleTick()
                                        onSaveApiKey(keyDraft.trim())
                                        keyDraft = ""
                                        showKeyEditor = false
                                    }
                                },
                                enabled = keyDraft.isNotBlank(),
                                modifier = Modifier.weight(1.4f),
                            ) {
                                Text("Save Key")
                            }
                        }
                    }
                }
            }

            if (voiceNotice != null) {
                Text(
                    text = voiceNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.tertiary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                )
            }

            // Messages or Starter Chips
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (chatState.messages.isEmpty()) {
                    item(key = "chat_welcome") {
                        GlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Voice & Save-Aware Mistria Companion",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "Tap the mic to speak hands-free while playing, ask for daily plans, log donations/quests/goals automatically, or snap a photo of your screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.primaryContainer,
                                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                if (hasApiKey) {
                                                    launchVoiceInput()
                                                } else {
                                                    showKeyEditor = true
                                                }
                                            },
                                    ) {
                                        Text(
                                            text = "🎙️ Speak to Caldarus",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onPrimaryContainer,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 8.dp,
                                            ),
                                        )
                                    }
                                    STARTER_PROMPTS.forEach { starter ->
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.secondaryContainer,
                                            border = BorderStroke(1.dp, glass.glassBorder),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (hasApiKey) {
                                                        subtleTick()
                                                        onSendMessage(starter.prompt, null)
                                                    } else {
                                                        showKeyEditor = true
                                                    }
                                                },
                                        ) {
                                            Text(
                                                text = starter.chipLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = scheme.onSecondaryContainer,
                                                modifier = Modifier.padding(
                                                    horizontal = 12.dp,
                                                    vertical = 8.dp,
                                                ),
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.secondaryContainer,
                                        border = BorderStroke(1.dp, glass.glassBorder),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { launchCameraCapture() },
                                    ) {
                                        Text(
                                            text = "📷 Scan screen",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSecondaryContainer,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 8.dp,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(
                    items = chatState.messages,
                    key = { it.id },
                ) { msg ->
                    ChatMessageBubble(
                        msg = msg,
                        onSpeak = { speakText(msg.text) },
                    )
                }
            }

            // Staged image preview pill
            val img = stagedImage
            if (img != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        bitmap = img.previewBitmap.asImageBitmap(),
                        contentDescription = "Attached screen photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Text(
                        text = "Photo ready — type or tap mic to ask",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { stagedImage = null },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove photo",
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Composer bar
            Surface(
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorder),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { launchCameraCapture() },
                        enabled = !chatState.isStreaming,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant.copy(alpha = 0.65f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Take screen photo",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        enabled = !chatState.isStreaming,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant.copy(alpha = 0.65f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Pick screenshot",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        shape = RoundedCornerShape(20.dp),
                        placeholder = {
                            Text(
                                text = if (stagedImage != null) "Ask or tap mic…" else "Ask, log, or tap mic…",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glass.glassSurface,
                            unfocusedContainerColor = glass.glassSurface,
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = glass.glassBorder,
                        ),
                    )

                    val hasPayload = inputText.isNotBlank() || stagedImage != null
                    IconButton(
                        onClick = {
                            if (hasPayload) {
                                submitCurrent()
                            } else if (hasApiKey) {
                                launchVoiceInput()
                            } else {
                                showKeyEditor = true
                            }
                        },
                        enabled = !chatState.isStreaming,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (!chatState.isStreaming) scheme.primary else scheme.surfaceVariant
                            ),
                    ) {
                        when {
                            chatState.isStreaming -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = scheme.primary,
                                )
                            }
                            hasPayload -> {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Speak to Caldarus",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    msg: ChatMessage,
    onSpeak: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!msg.isUser) {
            VillagerAvatarBadge(
                name = "Caldarus",
                villagerId = "caldarus",
                accentHex = "#2ea86f",
                size = 32.dp,
                modifier = Modifier.padding(top = 2.dp, end = 8.dp),
            )
        }

        Column(
            modifier = Modifier.widthIn(max = 300.dp),
            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (msg.isUser) 18.dp else 6.dp,
                    topEnd = if (msg.isUser) 6.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp,
                ),
                color = when {
                    msg.isError -> scheme.errorContainer
                    msg.isUser -> scheme.primaryContainer
                    else -> glass.glassSurface
                },
                border = BorderStroke(
                    1.dp,
                    if (msg.isUser) scheme.primary.copy(alpha = 0.45f) else glass.glassBorder,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (msg.imagePreview != null) {
                        Image(
                            bitmap = msg.imagePreview.asImageBitmap(),
                            contentDescription = "Attached image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }

                    if (msg.text.isNotEmpty()) {
                        Text(
                            text = formatSimpleMarkdown(msg.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                msg.isError -> scheme.onErrorContainer
                                msg.isUser -> scheme.onPrimaryContainer
                                else -> scheme.onSurface
                            },
                        )
                    } else if (msg.isStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = scheme.primary,
                            )
                            Text(
                                text = "Caldarus is consulting the almanac…",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }

                    // One-tap read-aloud button on finished Caldarus replies
                    if (!msg.isUser && !msg.isStreaming && !msg.isError && msg.text.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onSpeak)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Listen to reply",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Listen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Room SQLite Action Confirmation Chips
            if (msg.actions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    msg.actions.forEach { actionLabel ->
                        Surface(
                            shape = CircleShape,
                            color = glass.glassCompleteBg,
                            border = BorderStroke(1.dp, glass.glassCompleteBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.glassCompleteFg,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSimpleMarkdown(raw: String) = buildAnnotatedString {
    val parts = raw.split("**")
    parts.forEachIndexed { idx, segment ->
        if (idx % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                append(segment)
            }
        } else {
            append(segment)
        }
    }
}
