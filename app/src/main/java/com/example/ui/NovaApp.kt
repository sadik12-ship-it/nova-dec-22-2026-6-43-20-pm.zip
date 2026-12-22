package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ConversationEntity
import com.example.ui.components.NovaLogoMark
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.NovaBorder
import com.example.ui.theme.NovaBrandGradient
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaObsidian
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.NovaPurpleLight
import com.example.ui.theme.NovaSurfaceElevated
import com.example.ui.theme.NovaSurfaceHighlight
import com.example.ui.theme.NovaTextPrimary
import com.example.ui.theme.NovaTextSecondary
import com.example.ui.theme.NovaTextTertiary
import kotlinx.coroutines.launch

@Composable
fun NovaApp(viewModel: NovaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val webSearchEnabled by viewModel.webSearchEnabled.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    // Voice flows
    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceManager.partialText.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceManager.rmsLevel.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceManager.voiceError.collectAsStateWithLifecycle()
    val voiceReplyText by viewModel.voiceReplyText.collectAsStateWithLifecycle()
    val voiceLangTag by viewModel.voiceLangTag.collectAsStateWithLifecycle()

    // Show transient toast messages via Snackbar
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { viewModel.attachFromUri(it, fallbackType = "image") }
    }

    // Zero-permission Document / PDF Picker
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.attachFromUri(it, fallbackType = "pdf") }
    }

    // Runtime Microphone Permission
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.navigateTo(NovaDestination.VOICE)
            viewModel.startVoiceListening()
        } else {
            viewModel.showToast(context.getString(R.string.error_mic_permission))
        }
    }

    // Runtime Notification Permission (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.showToast("Notifications enabled!")
        } else {
            viewModel.showToast(context.getString(R.string.error_notification_permission))
        }
    }

    val openVoiceWithPermission = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.navigateTo(NovaDestination.VOICE)
            viewModel.startVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val requestNotifIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = destination == NovaDestination.CHAT,
            drawerContent = {
                NovaDrawerContent(
                    conversations = conversations,
                    activeConversationId = activeConversationId,
                    memoryCount = memories.size,
                    activeReminderCount = reminders.count { it.isEnabled },
                    onNewChat = {
                        viewModel.startNewChat()
                        scope.launch { drawerState.close() }
                    },
                    onSelectConversation = { id ->
                        viewModel.selectConversation(id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                    onOpenVoice = {
                        scope.launch { drawerState.close() }
                        openVoiceWithPermission()
                    },
                    onOpenMemory = {
                        viewModel.navigateTo(NovaDestination.MEMORY)
                        scope.launch { drawerState.close() }
                    },
                    onOpenReminders = {
                        requestNotifIfNeeded()
                        viewModel.navigateTo(NovaDestination.REMINDERS)
                        scope.launch { drawerState.close() }
                    },
                    onOpenSettings = {
                        viewModel.navigateTo(NovaDestination.SETTINGS)
                        scope.launch { drawerState.close() }
                    },
                )
            },
        ) {
            when (destination) {
                NovaDestination.CHAT -> {
                    ChatScreen(
                        messages = messages,
                        generationState = generationState,
                        pendingAttachment = pendingAttachment,
                        webSearchEnabled = webSearchEnabled,
                        memoryCount = memories.size,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onNewChat = { viewModel.startNewChat() },
                        onSendMessage = { text ->
                            if (text.contains("notif", ignoreCase = true) ||
                                text.contains("remind", ignoreCase = true) ||
                                text.contains("নোটিফিকেশন") ||
                                text.contains("রিমাইন্ডার")
                            ) {
                                requestNotifIfNeeded()
                            }
                            viewModel.sendMessage(text)
                        },
                        onStopGeneration = { viewModel.stopGeneration() },
                        onToggleWebSearch = { viewModel.toggleWebSearch() },
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onPickFile = {
                            docPickerLauncher.launch(
                                arrayOf(
                                    "application/pdf",
                                    "text/*",
                                    "application/json",
                                    "application/xml",
                                ),
                            )
                        },
                        onClearAttachment = { viewModel.clearAttachment() },
                        onOpenVoice = openVoiceWithPermission,
                        onOpenReminders = {
                            requestNotifIfNeeded()
                            viewModel.navigateTo(NovaDestination.REMINDERS)
                        },
                        onOpenMemory = { viewModel.navigateTo(NovaDestination.MEMORY) },
                        onSpeakText = { viewModel.speakMessage(it) },
                        onSaveToMemory = { snippet ->
                            viewModel.addMemory(snippet, "General")
                        },
                        onCopiedToast = { viewModel.showToast("Copied to clipboard") },
                    )
                }

                NovaDestination.VOICE -> {
                    VoiceScreen(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        rmsLevel = rmsLevel,
                        partialTranscript = partialTranscript,
                        replyText = voiceReplyText,
                        voiceError = voiceError,
                        generationState = generationState,
                        languageTag = voiceLangTag,
                        onToggleLanguage = { viewModel.toggleVoiceLanguage() },
                        onStartListening = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) viewModel.startVoiceListening()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onStopListening = { viewModel.voiceManager.stopListening() },
                        onStopSpeaking = { viewModel.stopSpeaking() },
                        onClose = { viewModel.navigateTo(NovaDestination.CHAT) },
                    )
                }

                NovaDestination.MEMORY -> {
                    MemoryScreen(
                        memories = memories,
                        memoryEnabled = settings.memoryEnabled,
                        onToggleMemoryEnabled = { viewModel.setMemoryEnabled(it) },
                        onAddMemory = { fact, cat -> viewModel.addMemory(fact, cat) },
                        onDeleteMemory = { id -> viewModel.deleteMemory(id) },
                        onBack = { viewModel.navigateTo(NovaDestination.CHAT) },
                    )
                }

                NovaDestination.REMINDERS -> {
                    RemindersScreen(
                        reminders = reminders,
                        onCreateReminder = { title, message, h, m, daily ->
                            requestNotifIfNeeded()
                            viewModel.createManualReminder(title, message, h, m, daily)
                        },
                        onToggleReminder = { reminder, enabled ->
                            viewModel.toggleReminder(reminder, enabled)
                        },
                        onDeleteReminder = { viewModel.deleteReminder(it) },
                        onQuickSetting = { setting ->
                            val res = viewModel.deviceActionExecutor.openDeviceSetting(setting)
                            viewModel.showToast(res.title)
                        },
                        onToggleFlashlight = { enabled ->
                            val res = viewModel.deviceActionExecutor.toggleFlashlight(enabled)
                            viewModel.showToast(res.title)
                        },
                        onAddQuickSettingsTile = { viewModel.requestAddQuickSettingsTile() },
                        onBack = { viewModel.navigateTo(NovaDestination.CHAT) },
                    )
                }

                NovaDestination.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        onLanguageChange = { viewModel.setLanguage(it) },
                        onMemoryToggle = { viewModel.setMemoryEnabled(it) },
                        onAutoSpeakToggle = { viewModel.setAutoSpeak(it) },
                        onDefaultWebSearchToggle = { viewModel.setDefaultWebSearch(it) },
                        onSpeechRateChange = { viewModel.setSpeechRate(it) },
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onRequestNotifPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.showToast("Notifications are already enabled.")
                            }
                        },
                        onOpenExactAlarmSettings = {
                            viewModel.deviceActionExecutor.openExactAlarmSettings()
                        },
                        onAddQuickSettingsTile = { viewModel.requestAddQuickSettingsTile() },
                        onClearAllChats = { viewModel.clearAllConversations() },
                        onClearAllMemories = { viewModel.clearAllMemories() },
                        onBack = { viewModel.navigateTo(NovaDestination.CHAT) },
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp),
        )
    }
}

@Composable
private fun NovaDrawerContent(
    conversations: List<ConversationEntity>,
    activeConversationId: Long?,
    memoryCount: Int,
    activeReminderCount: Int,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = NovaObsidian,
        drawerContentColor = NovaTextPrimary,
        modifier = Modifier.width(304.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                NovaLogoMark(size = 36.dp)
                Column {
                    Text(
                        text = "NOVA",
                        style = MaterialTheme.typography.titleLarge.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = NovaTextPrimary,
                    )
                    Text(
                        text = "AI Personal Assistant",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaPurpleLight,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // New Chat Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNewChat)
                    .testTag("drawer_new_chat"),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier
                        .background(NovaBrandGradient)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                    )
                    Text(
                        text = "New Chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Feature Links
            DrawerNavRow(
                icon = Icons.Rounded.GraphicEq,
                label = "Voice Live",
                accent = NovaCyan,
                onClick = onOpenVoice,
            )
            DrawerNavRow(
                icon = Icons.Rounded.Psychology,
                label = "Memory",
                badge = if (memoryCount > 0) memoryCount.toString() else null,
                accent = NovaPurpleLight,
                onClick = onOpenMemory,
            )
            DrawerNavRow(
                icon = Icons.Rounded.NotificationsActive,
                label = "Reminders & Controls",
                badge = if (activeReminderCount > 0) activeReminderCount.toString() else null,
                accent = NovaBlue,
                onClick = onOpenReminders,
            )
            DrawerNavRow(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                accent = NovaTextSecondary,
                onClick = onOpenSettings,
            )

            HorizontalDivider(
                color = NovaBorder,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            Text(
                text = "Recent Chats",
                style = MaterialTheme.typography.labelMedium,
                color = NovaTextTertiary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (conversations.isEmpty()) {
                    item {
                        Text(
                            text = "Your conversations will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaTextTertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    items(conversations, key = { it.id }) { conv ->
                        val active = conv.id == activeConversationId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectConversation(conv.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) NovaSurfaceHighlight else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, NovaPurple.copy(alpha = 0.4f)) else null,
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = if (active) NovaPurpleLight else NovaTextTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) NovaTextPrimary else NovaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = NovaTextTertiary,
                                        modifier = Modifier.size(16.dp),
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
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = NovaTextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = accent.copy(alpha = 0.2f),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
