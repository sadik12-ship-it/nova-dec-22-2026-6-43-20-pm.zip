package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MessageEntity
import com.example.data.NovaJsonCodec
import com.example.data.PendingAttachment
import com.example.ui.GenerationUiState
import com.example.ui.components.NovaActionCard
import com.example.ui.components.NovaLogoMark
import com.example.ui.components.NovaMarkdownText
import com.example.ui.components.NovaThinkingPulse
import com.example.ui.components.NovaWebSourceChips
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.NovaBackgroundGradient
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBorderBright
import com.example.ui.theme.NovaBrandGradient
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaError
import com.example.ui.theme.NovaIndigo
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.NovaPurpleLight
import com.example.ui.theme.NovaSurface
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceHighlight
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaTextTertiary
import com.example.ui.theme.NovaUserBubbleGradient
import com.example.ui.theme.NovaVoidBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    messages: List<MessageEntity>,
    generationState: GenerationUiState,
    pendingAttachment: PendingAttachment?,
    webSearchEnabled: Boolean,
    memoryCount: Int,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onToggleWebSearch: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onClearAttachment: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenMemory: () -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveToMemory: (String) -> Unit,
    onCopiedToast: () -> Unit,
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var showAttachSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val isGenerating = generationState is GenerationUiState.Loading ||
        generationState is GenerationUiState.SearchingWeb ||
        generationState is GenerationUiState.Streaming

    LaunchedEffect(messages.size, generationState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(
                index = (messages.size + if (isGenerating) 1 else 0).coerceAtLeast(0),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaBackgroundGradient),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Bar (ChatGPT / Gemini style)
            NovaTopBar(
                webSearchEnabled = webSearchEnabled,
                memoryCount = memoryCount,
                onOpenDrawer = onOpenDrawer,
                onNewChat = onNewChat,
                onOpenVoice = onOpenVoice,
            )

            // Main Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (messages.isEmpty() && !isGenerating) {
                    NovaEmptyWelcomeState(
                        onQuickPrompt = { prompt ->
                            onSendMessage(prompt)
                        },
                        onPickImage = onPickImage,
                        onPickFile = onPickFile,
                        onOpenVoice = onOpenVoice,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            if (msg.role == "user") {
                                UserMessageBubble(message = msg)
                            } else {
                                AssistantMessageBlock(
                                    message = msg,
                                    onCopy = {
                                        copyToClipboard(context, msg.content)
                                        onCopiedToast()
                                    },
                                    onSpeak = { onSpeakText(msg.content) },
                                    onSaveMemory = {
                                        onSaveToMemory(msg.content.take(220))
                                    },
                                )
                            }
                        }

                        if (generationState is GenerationUiState.SearchingWeb) {
                            item(key = "searching_web") {
                                StreamingAssistantShell {
                                    NovaThinkingPulse(label = "Searching the live web…")
                                }
                            }
                        } else if (generationState is GenerationUiState.Loading) {
                            item(key = "thinking") {
                                StreamingAssistantShell {
                                    NovaThinkingPulse(label = "NOVA is thinking…")
                                }
                            }
                        } else if (generationState is GenerationUiState.Streaming) {
                            item(key = "streaming") {
                                StreamingAssistantShell {
                                    NovaMarkdownText(text = generationState.text)
                                    NovaThinkingPulse(label = "Generating…")
                                }
                            }
                        }
                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            // Floating Pill Composer Area
            NovaComposer(
                inputText = inputText,
                onInputChange = { inputText = it },
                pendingAttachment = pendingAttachment,
                webSearchEnabled = webSearchEnabled,
                isGenerating = isGenerating,
                onAttachClick = { showAttachSheet = true },
                onClearAttachment = onClearAttachment,
                onToggleWebSearch = onToggleWebSearch,
                onOpenVoice = onOpenVoice,
                onOpenReminders = onOpenReminders,
                onOpenMemory = onOpenMemory,
                onSend = {
                    val text = inputText.trim()
                    if (text.isNotEmpty() || pendingAttachment != null) {
                        onSendMessage(text)
                        inputText = ""
                    }
                },
                onStop = onStopGeneration,
            )
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NovaSurface,
            contentColor = NovaTextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Add to NOVA",
                    style = MaterialTheme.typography.titleLarge,
                    color = NovaTextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AttachOptionCard(
                        icon = Icons.Rounded.Image,
                        label = "Photo",
                        sub = "Vision AI",
                        accent = NovaPurpleLight,
                        onClick = {
                            showAttachSheet = false
                            onPickImage()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AttachOptionCard(
                        icon = Icons.Rounded.PictureAsPdf,
                        label = "PDF / File",
                        sub = "Read & summarize",
                        accent = NovaCyan,
                        onClick = {
                            showAttachSheet = false
                            onPickFile()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AttachOptionCard(
                        icon = Icons.Rounded.NotificationsActive,
                        label = "Reminder",
                        sub = "Schedule alert",
                        accent = NovaBlue,
                        onClick = {
                            showAttachSheet = false
                            onOpenReminders()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AttachOptionCard(
                        icon = Icons.Rounded.GraphicEq,
                        label = "Voice Live",
                        sub = "Talk & listen",
                        accent = NovaPurple,
                        onClick = {
                            showAttachSheet = false
                            onOpenVoice()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NovaTopBar(
    webSearchEnabled: Boolean,
    memoryCount: Int,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onOpenVoice: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onOpenDrawer,
            modifier = Modifier.testTag("drawer_menu_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.cd_open_menu),
                tint = NovaTextPrimary,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            NovaLogoMark(size = 28.dp)
            Column {
                Text(
                    text = "NOVA",
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = NovaTextPrimary,
                )
            }
            if (webSearchEnabled) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = NovaCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "WEB",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            } else if (memoryCount > 0) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = NovaPurple.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NovaPurple.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "$memoryCount MEM",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaPurpleLight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenVoice,
            modifier = Modifier.testTag("topbar_voice_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = stringResource(R.string.cd_voice_chat),
                tint = NovaBlue,
            )
        }

        IconButton(
            onClick = onNewChat,
            modifier = Modifier.testTag("new_chat_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = stringResource(R.string.cd_new_chat),
                tint = NovaTextPrimary,
            )
        }
    }
}

@Composable
private fun NovaEmptyWelcomeState(
    onQuickPrompt: (String) -> Unit,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onOpenVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 20.dp)
            .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Cosmic nebula glow behind user's NOVA icon
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                NovaPurple.copy(alpha = 0.45f),
                                NovaBlue.copy(alpha = 0.25f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Surface(
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(24.dp),
                color = NovaVoidBlack,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = NovaBrandGradient,
                ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.nova_logo),
                    contentDescription = stringResource(R.string.cd_nova_logo),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "How can I help you today?",
            style = MaterialTheme.typography.headlineMedium,
            color = NovaTextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "কথা বলুন, প্রশ্ন করুন, ফোনের সেটিং পরিবর্তন বা রিমাইন্ডার সেট করুন",
            style = MaterialTheme.typography.bodyMedium,
            color = NovaTextSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(28.dp))

        // 2x2 starter prompt grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StarterPromptCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "7:00 AM Alert",
                    subtitle = "সকাল ৭:০০ টায় Notification দাও",
                    accent = NovaBlue,
                    onClick = { onQuickPrompt("সকাল ৭:০০ এর সময় আমায় একটি Notification দাও: Good Morning, দিন শুরু করার সময়!") },
                    modifier = Modifier.weight(1f),
                )
                StarterPromptCard(
                    icon = Icons.Rounded.Settings,
                    title = "Phone Settings",
                    subtitle = "Wi-Fi / Flashlight / Volume",
                    accent = NovaPurpleLight,
                    onClick = { onQuickPrompt("আমার ফোনের Wi-Fi সেটিং ওপেন করো") },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StarterPromptCard(
                    icon = Icons.Rounded.Language,
                    title = "Web Search",
                    subtitle = "ইন্টারনেটে তথ্য খুঁজুন",
                    accent = NovaCyan,
                    onClick = { onQuickPrompt("Search the web for the latest James Webb Space Telescope discoveries and summarize in Bengali") },
                    modifier = Modifier.weight(1f),
                )
                StarterPromptCard(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Voice Mode",
                    subtitle = "কথা বলুন ও শুনুন",
                    accent = NovaPurple,
                    onClick = onOpenVoice,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickUploadPill(
                    icon = Icons.Rounded.Image,
                    label = "Ask with Photo",
                    onClick = onPickImage,
                    modifier = Modifier.weight(1f),
                )
                QuickUploadPill(
                    icon = Icons.Rounded.UploadFile,
                    label = "Upload PDF / File",
                    onClick = onPickFile,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StarterPromptCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = NovaSurfaceElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, NovaBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = NovaTextPrimary,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NovaTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickUploadPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(99.dp),
        color = NovaSurface,
        border = BorderStroke(1.dp, NovaBorderBright.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NovaPurpleLight,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NovaTextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UserMessageBubble(message: MessageEntity) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, NovaPurple.copy(alpha = 0.35f)),
        ) {
            Column(
                modifier = Modifier
                    .background(NovaUserBubbleGradient)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (message.attachmentUri != null && message.attachmentType == "image") {
                    AsyncImage(
                        model = message.attachmentUri,
                        contentDescription = message.attachmentName ?: "Attached photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else if (message.attachmentName != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NovaVoidBlack.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (message.attachmentType == "pdf") {
                                    Icons.Rounded.PictureAsPdf
                                } else {
                                    Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = NovaCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = message.attachmentName,
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NovaTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun StreamingAssistantShell(
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NovaLogoMark(size = 28.dp, modifier = Modifier.padding(top = 2.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    message: MessageEntity,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onSaveMemory: () -> Unit,
) {
    val actions = remember(message.actionsJson) { NovaJsonCodec.decodeActions(message.actionsJson) }
    val webSources = remember(message.webSourcesJson) { NovaJsonCodec.decodeWebSources(message.webSourcesJson) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NovaLogoMark(size = 28.dp, modifier = Modifier.padding(top = 2.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    actions.forEach { action ->
                        NovaActionCard(action = action)
                    }
                }
            }

            if (message.isError) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NovaError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NovaError.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NovaError,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                NovaMarkdownText(text = message.content)
            }

            if (webSources.isNotEmpty()) {
                NovaWebSourceChips(sources = webSources)
            }

            if (!message.isError) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_speak_text),
                            tint = NovaTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_text),
                            tint = NovaTextSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(onClick = onSaveMemory) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = stringResource(R.string.cd_save_memory),
                            tint = NovaTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaComposer(
    inputText: String,
    onInputChange: (String) -> Unit,
    pendingAttachment: PendingAttachment?,
    webSearchEnabled: Boolean,
    isGenerating: Boolean,
    onAttachClick: () -> Unit,
    onClearAttachment: () -> Unit,
    onToggleWebSearch: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenMemory: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pending Attachment Preview Strip
        AnimatedVisibility(visible = pendingAttachment != null) {
            pendingAttachment?.let { att ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NovaSurfaceElevated,
                    border = BorderStroke(1.dp, NovaPurple.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (att.type == "image") {
                            AsyncImage(
                                model = att.uriString,
                                contentDescription = att.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = if (att.type == "pdf") Icons.Rounded.PictureAsPdf else Icons.Rounded.Description,
                                contentDescription = null,
                                tint = NovaCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = NovaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when (att.type) {
                                    "image" -> "Image ready for Vision AI"
                                    "pdf" -> "PDF ready to read"
                                    else -> "File attached"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaTextSecondary,
                            )
                        }
                        IconButton(onClick = onClearAttachment) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_attachment),
                                tint = NovaTextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Quick Mode Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ComposerModeChip(
                icon = Icons.Rounded.Language,
                label = if (webSearchEnabled) "Web ON" else "Web Search",
                active = webSearchEnabled,
                activeColor = NovaCyan,
                onClick = onToggleWebSearch,
                testTag = "web_search_chip",
            )
            ComposerModeChip(
                icon = Icons.Rounded.NotificationsActive,
                label = "Remind",
                active = false,
                activeColor = NovaBlue,
                onClick = onOpenReminders,
                testTag = "reminders_chip",
            )
            ComposerModeChip(
                icon = Icons.Rounded.Psychology,
                label = "Memory",
                active = false,
                activeColor = NovaPurpleLight,
                onClick = onOpenMemory,
                testTag = "memory_chip",
            )
            ComposerModeChip(
                icon = Icons.Rounded.GraphicEq,
                label = "Voice Live",
                active = false,
                activeColor = NovaPurple,
                onClick = onOpenVoice,
                testTag = "voice_chip",
            )
        }

        // Main Floating Pill Input
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NovaPurple.copy(alpha = 0.55f),
                            NovaBorder,
                            NovaBlue.copy(alpha = 0.55f),
                        ),
                    ),
                    shape = RoundedCornerShape(28.dp),
                ),
            shape = RoundedCornerShape(28.dp),
            color = NovaSurfaceElevated,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(
                    onClick = onAttachClick,
                    modifier = Modifier.testTag("attach_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_attach_file),
                        tint = NovaPurpleLight,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Ask NOVA anything…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = NovaTextTertiary,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = NovaTextPrimary),
                        cursorBrush = SolidColor(NovaPurpleLight),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSend() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_input"),
                    )
                }

                val hasContent = inputText.isNotBlank() || pendingAttachment != null
                AnimatedContent(
                    targetState = when {
                        isGenerating -> "stop"
                        hasContent -> "send"
                        else -> "voice"
                    },
                    label = "composer_action",
                ) { mode ->
                    when (mode) {
                        "stop" -> {
                            IconButton(
                                onClick = onStop,
                                modifier = Modifier.testTag("stop_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(NovaSurfaceHighlight)
                                        .border(1.dp, NovaBorderBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = stringResource(R.string.cd_stop_generation),
                                        tint = NovaTextPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        "send" -> {
                            IconButton(
                                onClick = onSend,
                                modifier = Modifier.testTag("send_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(NovaBrandGradient),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.cd_send_message),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        else -> {
                            IconButton(
                                onClick = onOpenVoice,
                                modifier = Modifier.testTag("voice_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(NovaBrandGradient),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = stringResource(R.string.cd_voice_chat),
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp),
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
private fun ComposerModeChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(99.dp),
        color = if (active) activeColor.copy(alpha = 0.16f) else NovaSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) activeColor.copy(alpha = 0.55f) else NovaBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else NovaTextSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) activeColor else NovaTextSecondary,
            )
        }
    }
}

@Composable
private fun AttachOptionCard(
    icon: ImageVector,
    label: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = NovaSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = NovaTextPrimary)
            Text(text = sub, style = MaterialTheme.typography.bodySmall, color = NovaTextSecondary)
        }
    }
}
