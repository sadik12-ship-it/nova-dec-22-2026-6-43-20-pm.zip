package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AttachmentLoader
import com.example.ai.LoadedAttachment
import com.example.ai.NovaAiService
import com.example.ai.NovaToolHandler
import com.example.ai.VoiceAssistantManager
import com.example.data.ConversationEntity
import com.example.data.MemoryEntity
import com.example.data.MessageEntity
import com.example.data.NovaActionResult
import com.example.data.NovaDatabase
import com.example.data.NovaJsonCodec
import com.example.data.NovaRepository
import com.example.data.NovaSettings
import com.example.data.PendingAttachment
import com.example.data.ReminderEntity
import com.example.data.UserPreferences
import com.example.data.WebSource
import com.example.service.DeviceActionExecutor
import com.example.service.ReminderScheduler
import com.example.service.WebSearchService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class NovaDestination {
    CHAT,
    VOICE,
    MEMORY,
    REMINDERS,
    SETTINGS,
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object SearchingWeb : GenerationUiState
    data object Loading : GenerationUiState
    data class Streaming(val text: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NovaViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "NovaViewModel"
    private val appContext = application.applicationContext

    private val repository = NovaRepository(NovaDatabase.getInstance(appContext).novaDao())
    private val userPreferences = UserPreferences(appContext)
    private val aiService = NovaAiService()
    private val webSearchService = WebSearchService()
    val deviceActionExecutor = DeviceActionExecutor(appContext)
    val voiceManager = VoiceAssistantManager(appContext)

    private val _currentDestination = MutableStateFlow(NovaDestination.CHAT)
    val currentDestination: StateFlow<NovaDestination> = _currentDestination.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<NovaSettings> = userPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NovaSettings())

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _webSearchEnabled = MutableStateFlow(false)
    val webSearchEnabled: StateFlow<Boolean> = _webSearchEnabled.asStateFlow()

    private val _voiceReplyText = MutableStateFlow("")
    val voiceReplyText: StateFlow<String> = _voiceReplyText.asStateFlow()

    private val _voiceLangTag = MutableStateFlow("bn-BD")
    val voiceLangTag: StateFlow<String> = _voiceLangTag.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var activeGenerationJob: Job? = null

    init {
        ReminderScheduler.ensureNotificationChannel(appContext)
        viewModelScope.launch {
            userPreferences.settings.collect { prefs ->
                _webSearchEnabled.value = prefs.defaultWebSearch
                if (prefs.language == "en") _voiceLangTag.value = "en-US"
                else if (prefs.language == "bn") _voiceLangTag.value = "bn-BD"
            }
        }
    }

    fun navigateTo(destination: NovaDestination) {
        if (destination != NovaDestination.VOICE) {
            voiceManager.stopListening()
            voiceManager.stopSpeaking()
        }
        _currentDestination.value = destination
    }

    fun selectConversation(conversationId: Long) {
        _activeConversationId.value = conversationId
        _generationState.value = GenerationUiState.Idle
        _currentDestination.value = NovaDestination.CHAT
    }

    fun startNewChat() {
        activeGenerationJob?.cancel()
        _activeConversationId.value = null
        _pendingAttachment.value = null
        _generationState.value = GenerationUiState.Idle
        _currentDestination.value = NovaDestination.CHAT
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            repository.deleteConversation(id)
            if (_activeConversationId.value == id) {
                _activeConversationId.value = null
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            repository.clearAllConversations()
            _activeConversationId.value = null
            showToast("All chats cleared")
        }
    }

    fun toggleWebSearch() {
        _webSearchEnabled.value = !_webSearchEnabled.value
    }

    fun toggleVoiceLanguage() {
        _voiceLangTag.value = if (_voiceLangTag.value == "bn-BD") "en-US" else "bn-BD"
    }

    fun attachFromUri(uri: Uri, fallbackType: String) {
        val meta = AttachmentLoader.inspectUri(appContext, uri, fallbackType)
        _pendingAttachment.value = meta
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _generationState.value = GenerationUiState.Idle
    }

    fun sendMessage(
        rawText: String,
        fromVoiceMode: Boolean = false,
    ) {
        val text = rawText.trim()
        val attachment = _pendingAttachment.value
        if (text.isEmpty() && attachment == null) return

        activeGenerationJob?.cancel()
        _pendingAttachment.value = null
        _generationState.value = GenerationUiState.Loading
        if (fromVoiceMode) {
            _voiceReplyText.value = ""
        }

        activeGenerationJob = viewModelScope.launch {
            try {
                val convId = _activeConversationId.value ?: run {
                    val title = text.ifBlank { attachment?.displayName ?: "New Chat" }.take(44)
                    val newId = repository.createConversation(title)
                    _activeConversationId.value = newId
                    newId
                }

                val historyBefore = repository.getMessagesOnce(convId)

                val userMsg = MessageEntity(
                    conversationId = convId,
                    role = "user",
                    content = text.ifBlank {
                        when (attachment?.type) {
                            "image" -> "Analyze this image"
                            "pdf" -> "Summarize this PDF document"
                            else -> "Analyze this attached file"
                        }
                    },
                    attachmentName = attachment?.displayName,
                    attachmentType = attachment?.type,
                    attachmentUri = attachment?.uriString,
                )
                repository.addMessage(userMsg)

                val loadedAttachment = if (attachment != null) {
                    val loaded = AttachmentLoader.loadPayload(appContext, attachment)
                    if (loaded is LoadedAttachment.ErrorPayload) {
                        repository.addMessage(
                            MessageEntity(
                                conversationId = convId,
                                role = "model",
                                content = loaded.reason,
                                isError = true,
                            ),
                        )
                        _generationState.value = GenerationUiState.Error(loaded.reason)
                        return@launch
                    }
                    loaded
                } else {
                    null
                }

                // Pre-fetch web search results if Web Search toggle is ON
                val preFetchedSources = if (_webSearchEnabled.value && text.isNotBlank()) {
                    _generationState.value = GenerationUiState.SearchingWeb
                    webSearchService.search(text)
                } else {
                    emptyList()
                }

                _generationState.value = GenerationUiState.Loading
                val currentMemories = repository.getMemoriesOnce()
                val currentReminders = repository.getEnabledRemindersOnce()
                val currentSettings = settings.value

                val toolHandler = buildToolHandler()
                val result = aiService.sendTurn(
                    historyMessages = historyBefore,
                    userText = text,
                    attachment = loadedAttachment,
                    preFetchedWebSources = preFetchedSources,
                    memories = currentMemories,
                    reminders = currentReminders,
                    languagePreference = currentSettings.language,
                    memoryEnabled = currentSettings.memoryEnabled,
                    webSearchForced = _webSearchEnabled.value,
                    toolHandler = toolHandler,
                    onStreamDelta = { partial ->
                        if (partial.isNotBlank()) {
                            _generationState.value = GenerationUiState.Streaming(partial)
                            if (fromVoiceMode) {
                                _voiceReplyText.value = partial
                            }
                        }
                    },
                )

                val finalReply = result.text.ifBlank {
                    "I received an empty response. Please try again."
                }

                repository.addMessage(
                    MessageEntity(
                        conversationId = convId,
                        role = "model",
                        content = finalReply,
                        actionsJson = NovaJsonCodec.encodeActions(result.actions),
                        webSourcesJson = NovaJsonCodec.encodeWebSources(result.webSources),
                        usedWebSearch = result.usedWebSearch,
                    ),
                )
                _generationState.value = GenerationUiState.Idle

                if (fromVoiceMode) {
                    _voiceReplyText.value = finalReply
                    voiceManager.speak(finalReply, currentSettings.speechRate)
                } else if (currentSettings.autoSpeakReplies) {
                    voiceManager.speak(finalReply, currentSettings.speechRate)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                val msg = "Request timed out. Please check your connection and try again."
                _generationState.value = GenerationUiState.Error(msg)
                persistErrorMessage(msg)
            } catch (e: CancellationException) {
                _generationState.value = GenerationUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val msg = e.localizedMessage ?: "NOVA hit an unexpected error."
                _generationState.value = GenerationUiState.Error(msg)
                persistErrorMessage(msg)
            }
        }
    }

    private suspend fun persistErrorMessage(errorText: String) {
        val convId = _activeConversationId.value ?: return
        runCatching {
            repository.addMessage(
                MessageEntity(
                    conversationId = convId,
                    role = "model",
                    content = errorText,
                    isError = true,
                ),
            )
        }
    }

    private fun buildToolHandler(): NovaToolHandler = object : NovaToolHandler {
        override suspend fun scheduleNotification(
            title: String,
            message: String,
            hour: Int?,
            minute: Int?,
            delayMinutes: Int?,
            dayOffset: Int?,
            repeatDaily: Boolean,
        ): Pair<NovaActionResult, JsonObject> {
            val triggerMillis = if (delayMinutes != null && delayMinutes > 0) {
                ReminderScheduler.computeDelayMillis(delayMinutes)
            } else {
                ReminderScheduler.computeTriggerMillis(
                    hour = hour ?: 7,
                    minute = minute ?: 0,
                    dayOffset = dayOffset,
                )
            }
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = triggerMillis }
            val resolvedHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val resolvedMin = cal.get(java.util.Calendar.MINUTE)

            val reminder = ReminderEntity(
                title = title,
                message = message,
                triggerAtMillis = triggerMillis,
                hour = resolvedHour,
                minute = resolvedMin,
                isRepeatingDaily = repeatDaily,
                isEnabled = true,
            )
            val id = repository.addReminder(reminder)
            val scheduledOk = ReminderScheduler.schedule(appContext, reminder.copy(id = id))
            val timeLabel = ReminderScheduler.formatDateTime(triggerMillis) +
                if (repeatDaily) " · Daily" else ""
            val action = NovaActionResult(
                type = "reminder",
                title = "Reminder: $title",
                subtitle = timeLabel,
                success = scheduledOk,
                relatedId = id,
            )
            val json = buildJsonObject {
                put("status", if (scheduledOk) "scheduled" else "failed")
                put("id", id)
                put("scheduled_for", timeLabel)
                put("title", title)
            }
            return action to json
        }

        override suspend fun setPhoneAlarm(
            hour: Int,
            minute: Int,
            label: String,
        ): Pair<NovaActionResult, JsonObject> {
            val action = deviceActionExecutor.setSystemAlarm(hour, minute, label)
            val json = buildJsonObject {
                put("status", if (action.success) "opened_clock_alarm" else "failed")
                put("time", ReminderScheduler.formatTime(hour, minute))
                put("label", label)
            }
            return action to json
        }

        override suspend fun setTimer(
            seconds: Int,
            label: String,
        ): Pair<NovaActionResult, JsonObject> {
            val action = deviceActionExecutor.setSystemTimer(seconds, label)
            val json = buildJsonObject {
                put("status", if (action.success) "opened_clock_timer" else "failed")
                put("seconds", seconds)
                put("label", label)
            }
            return action to json
        }

        override suspend fun adjustVolume(
            stream: String,
            action: String,
            percent: Int?,
        ): Pair<NovaActionResult, JsonObject> {
            val res = deviceActionExecutor.adjustVolume(stream, action, percent)
            val json = buildJsonObject {
                put("status", if (res.success) "updated" else "failed")
                put("result", res.subtitle)
            }
            return res to json
        }

        override suspend fun setRingerMode(mode: String): Pair<NovaActionResult, JsonObject> {
            val res = deviceActionExecutor.setRingerMode(mode)
            val json = buildJsonObject {
                put("status", if (res.success) "updated" else "needs_permission")
                put("detail", res.subtitle)
            }
            return res to json
        }

        override suspend fun toggleFlashlight(enabled: Boolean): Pair<NovaActionResult, JsonObject> {
            val res = deviceActionExecutor.toggleFlashlight(enabled)
            val json = buildJsonObject {
                put("status", if (res.success) "ok" else "failed")
                put("enabled", enabled)
                put("detail", res.subtitle)
            }
            return res to json
        }

        override suspend fun openDeviceSetting(setting: String): Pair<NovaActionResult, JsonObject> {
            val res = deviceActionExecutor.openDeviceSetting(setting)
            val json = buildJsonObject {
                put("status", "opened")
                put("setting", setting)
                put("detail", res.subtitle)
            }
            return res to json
        }

        override suspend fun saveMemory(
            fact: String,
            category: String,
        ): Pair<NovaActionResult, JsonObject> {
            val id = repository.addMemory(fact, category)
            val saved = id > 0
            val res = NovaActionResult(
                type = "memory",
                title = if (saved) "Saved to Memory" else "Already in Memory",
                subtitle = fact,
                success = true,
                relatedId = if (saved) id else null,
            )
            val json = buildJsonObject {
                put("status", if (saved) "saved" else "already_exists")
                put("fact", fact)
                put("category", category)
            }
            return res to json
        }

        override suspend fun searchWeb(
            query: String,
        ): Triple<List<WebSource>, NovaActionResult, JsonObject> {
            val sources = webSearchService.search(query)
            val action = NovaActionResult(
                type = "web",
                title = "Searched Web",
                subtitle = if (sources.isNotEmpty()) "${sources.size} live sources for \"$query\"" else "No direct hits for \"$query\"",
                success = sources.isNotEmpty(),
            )
            val json = buildJsonObject {
                put("query", query)
                put("result_count", sources.size)
                put(
                    "results",
                    buildJsonArray {
                        sources.forEach { s ->
                            add(
                                buildJsonObject {
                                    put("title", s.title)
                                    put("url", s.url)
                                    put("snippet", s.snippet)
                                },
                            )
                        }
                    },
                )
            }
            return Triple(sources, action, json)
        }
    }

    // Memory CRUD
    fun addMemory(fact: String, category: String) {
        viewModelScope.launch {
            val id = repository.addMemory(fact, category)
            if (id > 0) showToast("Memory saved")
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
            showToast("All memories cleared")
        }
    }

    // Reminders CRUD
    fun createManualReminder(
        title: String,
        message: String,
        hour: Int,
        minute: Int,
        repeatDaily: Boolean,
    ) {
        viewModelScope.launch {
            val triggerMillis = ReminderScheduler.computeTriggerMillis(hour, minute)
            val entity = ReminderEntity(
                title = title.ifBlank { "NOVA Reminder" },
                message = message.ifBlank { title.ifBlank { "Reminder from NOVA" } },
                triggerAtMillis = triggerMillis,
                hour = hour,
                minute = minute,
                isRepeatingDaily = repeatDaily,
                isEnabled = true,
            )
            val id = repository.addReminder(entity)
            ReminderScheduler.schedule(appContext, entity.copy(id = id))
            showToast("Notification set for ${ReminderScheduler.formatDateTime(triggerMillis)}")
        }
    }

    fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = if (enabled) {
                val nextTrigger = if (reminder.triggerAtMillis <= System.currentTimeMillis()) {
                    ReminderScheduler.computeTriggerMillis(reminder.hour, reminder.minute)
                } else {
                    reminder.triggerAtMillis
                }
                val r = reminder.copy(isEnabled = true, triggerAtMillis = nextTrigger)
                ReminderScheduler.schedule(appContext, r)
                r
            } else {
                ReminderScheduler.cancel(appContext, reminder.id)
                reminder.copy(isEnabled = false)
            }
            repository.updateReminder(updated)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancel(appContext, reminder.id)
            repository.deleteReminder(reminder.id)
        }
    }

    // Preferences
    fun setLanguage(lang: String) {
        viewModelScope.launch { userPreferences.setLanguage(lang) }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setMemoryEnabled(enabled) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setAutoSpeak(enabled) }
    }

    fun setDefaultWebSearch(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setDefaultWebSearch(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { userPreferences.setSpeechRate(rate) }
    }

    fun startVoiceListening() {
        voiceManager.startListening(languageTag = _voiceLangTag.value) { spokenText ->
            if (spokenText.isNotBlank()) {
                sendMessage(spokenText, fromVoiceMode = true)
            }
        }
    }

    fun speakMessage(text: String) {
        voiceManager.speak(text, settings.value.speechRate)
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun requestAddQuickSettingsTile() {
        deviceActionExecutor.requestAddQuickSettingsTile { msg ->
            showToast(msg)
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
