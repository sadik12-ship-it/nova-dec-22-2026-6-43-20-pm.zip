package com.example.ai

import android.util.Log
import com.example.data.MemoryEntity
import com.example.data.MessageEntity
import com.example.data.NovaActionResult
import com.example.data.ReminderEntity
import com.example.data.WebSource
import com.example.service.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NovaTurnResult(
    val text: String,
    val actions: List<NovaActionResult>,
    val webSources: List<WebSource>,
    val usedWebSearch: Boolean,
)

interface NovaToolHandler {
    suspend fun scheduleNotification(
        title: String,
        message: String,
        hour: Int?,
        minute: Int?,
        delayMinutes: Int?,
        dayOffset: Int?,
        repeatDaily: Boolean,
    ): Pair<NovaActionResult, JsonObject>

    suspend fun setPhoneAlarm(
        hour: Int,
        minute: Int,
        label: String,
    ): Pair<NovaActionResult, JsonObject>

    suspend fun setTimer(
        seconds: Int,
        label: String,
    ): Pair<NovaActionResult, JsonObject>

    suspend fun adjustVolume(
        stream: String,
        action: String,
        percent: Int?,
    ): Pair<NovaActionResult, JsonObject>

    suspend fun setRingerMode(mode: String): Pair<NovaActionResult, JsonObject>

    suspend fun toggleFlashlight(enabled: Boolean): Pair<NovaActionResult, JsonObject>

    suspend fun openDeviceSetting(setting: String): Pair<NovaActionResult, JsonObject>

    suspend fun saveMemory(fact: String, category: String): Pair<NovaActionResult, JsonObject>

    suspend fun searchWeb(query: String): Triple<List<WebSource>, NovaActionResult, JsonObject>
}

class NovaAiService {
    companion object {
        private const val TAG = "NovaAiService"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_TOOL_ROUNDS = 3

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }

    private val novaTools: Tool by lazy {
        Tool.functionDeclarations(
            listOf(
                FunctionDeclaration(
                    name = "schedule_notification",
                    description = "Schedule a real phone notification reminder for the user at a specific time (e.g., 7:00 AM tomorrow, or after delay_minutes). Always use this when the user asks to be reminded or notified.",
                    parameters = mapOf(
                        "title" to Schema.string("Short reminder title"),
                        "message" to Schema.string("Helpful reminder body text"),
                        "hour" to Schema.integer("Hour in 24-hour format (0-23), e.g., 7 for 7:00 AM or 19 for 7:00 PM"),
                        "minute" to Schema.integer("Minute (0-59)"),
                        "delay_minutes" to Schema.integer("Relative delay in minutes from now, if user asked 'in X minutes'"),
                        "day_offset" to Schema.integer("0 for today, 1 for tomorrow"),
                        "repeat_daily" to Schema.boolean("True if the user wants this notification every day"),
                    ),
                    optionalParameters = listOf("hour", "minute", "delay_minutes", "day_offset", "repeat_daily"),
                ),
                FunctionDeclaration(
                    name = "set_phone_alarm",
                    description = "Set a real alarm in the user's Android Clock app.",
                    parameters = mapOf(
                        "hour" to Schema.integer("Hour in 24-hour format (0-23)"),
                        "minute" to Schema.integer("Minute (0-59)"),
                        "label" to Schema.string("Alarm label"),
                    ),
                    optionalParameters = listOf("label"),
                ),
                FunctionDeclaration(
                    name = "set_timer",
                    description = "Start a countdown timer in the user's Clock app.",
                    parameters = mapOf(
                        "seconds" to Schema.integer("Duration in seconds"),
                        "label" to Schema.string("Timer label"),
                    ),
                    optionalParameters = listOf("label"),
                ),
                FunctionDeclaration(
                    name = "adjust_volume",
                    description = "Directly change the phone's volume level (media, ring, alarm, notification, call).",
                    parameters = mapOf(
                        "stream" to Schema.enumeration(listOf("media", "ring", "alarm", "notification", "call")),
                        "action" to Schema.enumeration(listOf("up", "down", "mute", "unmute", "set")),
                        "percent" to Schema.integer("Target volume percentage 0-100 when action is 'set'"),
                    ),
                    optionalParameters = listOf("percent"),
                ),
                FunctionDeclaration(
                    name = "set_ringer_mode",
                    description = "Switch the phone ringer mode to normal, vibrate, or silent.",
                    parameters = mapOf(
                        "mode" to Schema.enumeration(listOf("normal", "vibrate", "silent")),
                    ),
                ),
                FunctionDeclaration(
                    name = "toggle_flashlight",
                    description = "Turn the phone flashlight/torch ON or OFF immediately.",
                    parameters = mapOf(
                        "enabled" to Schema.boolean("true to turn flashlight ON, false to turn OFF"),
                    ),
                ),
                FunctionDeclaration(
                    name = "open_device_setting",
                    description = "Open the exact Android system Settings screen or floating panel so the user can change Wi-Fi, Bluetooth, Brightness/Display, Volume/Sound, DND, Airplane mode, Battery Saver, Location, Hotspot, Notifications, Apps, or General Settings.",
                    parameters = mapOf(
                        "setting" to Schema.enumeration(
                            listOf(
                                "wifi",
                                "bluetooth",
                                "brightness",
                                "volume",
                                "dnd",
                                "airplane",
                                "battery",
                                "location",
                                "hotspot",
                                "notifications",
                                "apps",
                                "general",
                            ),
                        ),
                    ),
                ),
                FunctionDeclaration(
                    name = "save_memory",
                    description = "Save an important personal fact, preference, name, habit, or goal about the user so NOVA remembers it across all future conversations.",
                    parameters = mapOf(
                        "fact" to Schema.string("Concise factual memory about the user"),
                        "category" to Schema.enumeration(listOf("Personal", "Preference", "Work", "Goal", "General")),
                    ),
                ),
                FunctionDeclaration(
                    name = "search_web",
                    description = "Search the live internet (DuckDuckGo and Wikipedia in Bengali/English) for up-to-date facts, definitions, news, or information.",
                    parameters = mapOf(
                        "query" to Schema.string("Focused search query"),
                    ),
                ),
            ),
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content("system") { text(systemPrompt) },
        tools = listOf(novaTools),
    )

    private fun buildSystemPrompt(
        memories: List<MemoryEntity>,
        reminders: List<ReminderEntity>,
        languagePreference: String,
        memoryEnabled: Boolean,
        webSearchForced: Boolean,
    ): String {
        val nowFormatted = SimpleDateFormat("EEEE, d MMMM yyyy, h:mm a (HH:mm)", Locale.getDefault())
            .format(Date())
        val sb = StringBuilder()
        sb.appendLine("You are NOVA, a warm, intelligent, human-like personal AI assistant on Android.")
        sb.appendLine("Current local date and time on the user's phone: $nowFormatted.")
        when (languagePreference) {
            "bn" -> sb.appendLine("Reply primarily in natural, friendly Bengali (বাংলা) unless the user asks for English.")
            "en" -> sb.appendLine("Reply primarily in clear, natural English unless the user writes in Bengali.")
            else -> sb.appendLine("Mirror the user's language naturally: if they write or speak Bengali (বাংলা), reply in natural human-like Bengali; if English, reply in English.")
        }
        sb.appendLine()
        sb.appendLine("Capabilities & Tool Rules:")
        sb.appendLine("- You CAN take real actions on the user's phone using your tools:")
        sb.appendLine("  * Schedule notifications/reminders (e.g., 'সকাল ৭:০০ এর সময় আমায় Notification দাও' -> call schedule_notification with hour=7, minute=0).")
        sb.appendLine("  * Set alarms & timers via the Clock app.")
        sb.appendLine("  * Directly adjust volume, switch ringer mode (normal/vibrate/silent), and toggle flashlight ON/OFF.")
        sb.appendLine("  * Open Android Settings panels for Wi-Fi, Bluetooth, Brightness/Display, Sound, DND, Battery Saver, Airplane mode, Location, Hotspot, Notifications.")
        sb.appendLine("  * Remember important facts about the user using save_memory whenever they tell you their name, preferences, routines, or ask you to remember something.")
        sb.appendLine("  * Search the live web with search_web whenever asked about facts, current topics, biographies, science, or web info.")
        if (webSearchForced) {
            sb.appendLine("- Web Search mode is currently ON: prioritize live search context provided below and call search_web if needed for accuracy.")
        }
        sb.appendLine("- Format responses cleanly with short paragraphs, concise bullets, and code blocks when useful. Be conversational, honest about what Android allows, and never pretend an action happened unless the tool succeeded.")

        if (memoryEnabled && memories.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Long-term memories about this user:")
            memories.take(30).forEach { mem ->
                sb.appendLine("- [${mem.category}] ${mem.fact}")
            }
        }

        val activeReminders = reminders.filter { it.isEnabled }
        if (activeReminders.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("User's currently scheduled reminders:")
            activeReminders.take(10).forEach { r ->
                val daily = if (r.isRepeatingDaily) " (daily)" else ""
                sb.appendLine("- ${r.title}: ${ReminderScheduler.formatTime(r.hour, r.minute)}$daily")
            }
        }
        return sb.toString()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendTurn(
        historyMessages: List<MessageEntity>,
        userText: String,
        attachment: LoadedAttachment?,
        preFetchedWebSources: List<WebSource>,
        memories: List<MemoryEntity>,
        reminders: List<ReminderEntity>,
        languagePreference: String,
        memoryEnabled: Boolean,
        webSearchForced: Boolean,
        toolHandler: NovaToolHandler,
        onStreamDelta: (String) -> Unit,
    ): NovaTurnResult {
        val systemPrompt = buildSystemPrompt(
            memories = memories,
            reminders = reminders,
            languagePreference = languagePreference,
            memoryEnabled = memoryEnabled,
            webSearchForced = webSearchForced,
        )

        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory = historyMessages
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(20)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        val initialUserContent = buildUserContent(userText, attachment, preFetchedWebSources)
        val executedActions = mutableListOf<NovaActionResult>()
        val collectedSources = preFetchedWebSources.toMutableList()
        var usedWebSearch = preFetchedWebSources.isNotEmpty()

        val finalText = runWithFallback(primary, fallback) { model ->
            executedActions.clear()
            collectedSources.clear()
            collectedSources.addAll(preFetchedWebSources)
            usedWebSearch = preFetchedWebSources.isNotEmpty()

            val chat = model.startChat(history = chatHistory)
            var currentPrompt: Content = initialUserContent
            val accumulatedText = StringBuilder()

            for (round in 0 until MAX_TOOL_ROUNDS) {
                val pendingCalls = mutableListOf<FunctionCallPart>()
                chat.sendMessageStream(currentPrompt).collect { chunk ->
                    val calls = chunk.functionCalls
                    if (calls.isNotEmpty()) {
                        pendingCalls.addAll(calls)
                    }
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulatedText.append(delta)
                        onStreamDelta(accumulatedText.toString())
                    }
                }

                if (pendingCalls.isEmpty()) {
                    break
                }

                val responseParts = mutableListOf<FunctionResponsePart>()
                for (call in pendingCalls) {
                    val responseJson = executeToolCall(
                        call = call,
                        toolHandler = toolHandler,
                        onAction = { executedActions.add(it) },
                        onSources = { sources ->
                            usedWebSearch = true
                            collectedSources.addAll(sources)
                        },
                    )
                    responseParts.add(FunctionResponsePart(call.name, responseJson))
                }
                currentPrompt = Content(role = "function", parts = responseParts)
            }
            accumulatedText.toString()
        }

        val reply = finalText.trim().ifEmpty {
            if (executedActions.isNotEmpty()) {
                executedActions.joinToString("\n") { "✓ ${it.title} — ${it.subtitle}" }
            } else {
                ""
            }
        }

        return NovaTurnResult(
            text = reply,
            actions = executedActions.toList(),
            webSources = collectedSources.distinctBy { it.url },
            usedWebSearch = usedWebSearch,
        )
    }

    private fun buildUserContent(
        userText: String,
        attachment: LoadedAttachment?,
        webSources: List<WebSource>,
    ): Content = content("user") {
        if (webSources.isNotEmpty()) {
            val webBlock = buildString {
                appendLine("[Live Web Search Context]")
                webSources.forEachIndexed { idx, s ->
                    appendLine("${idx + 1}. ${s.title} (${s.url}): ${s.snippet}")
                }
                appendLine("[End Web Context]")
                appendLine()
            }
            text(webBlock)
        }
        when (attachment) {
            is LoadedAttachment.ImagePayload -> {
                image(attachment.bitmap)
                text(userText.ifBlank { "Please analyze and describe this image clearly." })
            }
            is LoadedAttachment.PdfPayload -> {
                inlineData(attachment.bytes, "application/pdf")
                text(
                    userText.ifBlank {
                        "Please read and summarize this PDF document (${attachment.displayName})."
                    },
                )
            }
            is LoadedAttachment.TextPayload -> {
                text(
                    "Attached file: ${attachment.displayName} (${attachment.mimeType})\n---\n${attachment.text}\n---\n\n" +
                        userText.ifBlank { "Please analyze and summarize this file." },
                )
            }
            else -> {
                text(userText)
            }
        }
    }

    private suspend fun executeToolCall(
        call: FunctionCallPart,
        toolHandler: NovaToolHandler,
        onAction: (NovaActionResult) -> Unit,
        onSources: (List<WebSource>) -> Unit,
    ): JsonObject {
        val args = call.args
        return when (call.name) {
            "schedule_notification" -> {
                val title = args.str("title") ?: "NOVA Reminder"
                val message = args.str("message") ?: title
                val hour = args.int("hour")
                val minute = args.int("minute")
                val delayMinutes = args.int("delay_minutes")
                val dayOffset = args.int("day_offset")
                val repeatDaily = args.bool("repeat_daily") ?: false
                val (action, json) = toolHandler.scheduleNotification(
                    title = title,
                    message = message,
                    hour = hour,
                    minute = minute,
                    delayMinutes = delayMinutes,
                    dayOffset = dayOffset,
                    repeatDaily = repeatDaily,
                )
                onAction(action)
                json
            }
            "set_phone_alarm" -> {
                val hour = args.int("hour") ?: 7
                val minute = args.int("minute") ?: 0
                val label = args.str("label") ?: "NOVA Alarm"
                val (action, json) = toolHandler.setPhoneAlarm(hour, minute, label)
                onAction(action)
                json
            }
            "set_timer" -> {
                val seconds = args.int("seconds") ?: 60
                val label = args.str("label") ?: "NOVA Timer"
                val (action, json) = toolHandler.setTimer(seconds, label)
                onAction(action)
                json
            }
            "adjust_volume" -> {
                val stream = args.str("stream") ?: "media"
                val actionName = args.str("action") ?: "up"
                val percent = args.int("percent")
                val (action, json) = toolHandler.adjustVolume(stream, actionName, percent)
                onAction(action)
                json
            }
            "set_ringer_mode" -> {
                val mode = args.str("mode") ?: "normal"
                val (action, json) = toolHandler.setRingerMode(mode)
                onAction(action)
                json
            }
            "toggle_flashlight" -> {
                val enabled = args.bool("enabled") ?: true
                val (action, json) = toolHandler.toggleFlashlight(enabled)
                onAction(action)
                json
            }
            "open_device_setting" -> {
                val setting = args.str("setting") ?: "general"
                val (action, json) = toolHandler.openDeviceSetting(setting)
                onAction(action)
                json
            }
            "save_memory" -> {
                val fact = args.str("fact").orEmpty()
                val category = args.str("category") ?: "General"
                val (action, json) = toolHandler.saveMemory(fact, category)
                onAction(action)
                json
            }
            "search_web" -> {
                val query = args.str("query").orEmpty()
                val (sources, action, json) = toolHandler.searchWeb(query)
                if (sources.isNotEmpty()) onSources(sources)
                onAction(action)
                json
            }
            else -> buildJsonObject {
                put("status", "unsupported_tool")
                put("tool", call.name)
            }
        }
    }

    private fun Map<String, JsonElement>.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun Map<String, JsonElement>.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull
            ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.toInt()

    private fun Map<String, JsonElement>.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
            ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull()
}
