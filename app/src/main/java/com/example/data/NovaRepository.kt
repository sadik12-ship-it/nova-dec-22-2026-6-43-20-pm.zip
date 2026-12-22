package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class NovaRepository(private val dao: NovaDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        dao.getMessagesOnce(conversationId)

    suspend fun createConversation(title: String): Long =
        dao.insertConversation(ConversationEntity(title = title.take(60)))

    suspend fun updateConversationHeader(id: Long, title: String) =
        dao.updateConversationHeader(id, title.take(60), System.currentTimeMillis())

    suspend fun touchConversation(id: Long) =
        dao.touchConversation(id, System.currentTimeMillis())

    suspend fun deleteConversation(id: Long) = dao.deleteConversation(id)

    suspend fun clearAllConversations() = dao.clearAllConversations()

    suspend fun addMessage(message: MessageEntity): Long {
        val id = dao.insertMessage(message)
        dao.touchConversation(message.conversationId, message.timestamp)
        return id
    }

    suspend fun getMemoriesOnce(): List<MemoryEntity> = dao.getMemoriesOnce()

    suspend fun addMemory(fact: String, category: String = "General"): Long {
        val trimmed = fact.trim()
        if (trimmed.isEmpty()) return -1L
        val existing = dao.getMemoriesOnce()
        if (existing.any { it.fact.equals(trimmed, ignoreCase = true) }) {
            return -1L
        }
        return dao.insertMemory(MemoryEntity(fact = trimmed, category = category))
    }

    suspend fun updateMemory(memory: MemoryEntity) = dao.updateMemory(memory)

    suspend fun deleteMemory(id: Long) = dao.deleteMemory(id)

    suspend fun clearAllMemories() = dao.clearAllMemories()

    suspend fun getEnabledRemindersOnce(): List<ReminderEntity> = dao.getEnabledRemindersOnce()

    suspend fun getReminderById(id: Long): ReminderEntity? = dao.getReminderById(id)

    suspend fun addReminder(reminder: ReminderEntity): Long = dao.insertReminder(reminder)

    suspend fun updateReminder(reminder: ReminderEntity) = dao.updateReminder(reminder)

    suspend fun setReminderEnabled(id: Long, enabled: Boolean) =
        dao.setReminderEnabled(id, enabled)

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)
}

object NovaJsonCodec {
    fun encodeActions(actions: List<NovaActionResult>): String? {
        if (actions.isEmpty()) return null
        val arr = JSONArray()
        actions.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("type", a.type)
                    put("title", a.title)
                    put("subtitle", a.subtitle)
                    put("success", a.success)
                    if (a.relatedId != null) put("relatedId", a.relatedId)
                },
            )
        }
        return arr.toString()
    }

    fun decodeActions(json: String?): List<NovaActionResult> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                NovaActionResult(
                    type = obj.optString("type", "setting"),
                    title = obj.optString("title"),
                    subtitle = obj.optString("subtitle"),
                    success = obj.optBoolean("success", true),
                    relatedId = if (obj.has("relatedId")) obj.optLong("relatedId") else null,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeWebSources(sources: List<WebSource>): String? {
        if (sources.isEmpty()) return null
        val arr = JSONArray()
        sources.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("title", s.title)
                    put("url", s.url)
                    put("snippet", s.snippet)
                },
            )
        }
        return arr.toString()
    }

    fun decodeWebSources(json: String?): List<WebSource> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                WebSource(
                    title = obj.optString("title"),
                    url = obj.optString("url"),
                    snippet = obj.optString("snippet"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
