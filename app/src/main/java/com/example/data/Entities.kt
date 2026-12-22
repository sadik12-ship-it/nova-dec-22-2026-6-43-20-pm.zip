package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("conversationId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // "user" | "model"
    val content: String,
    val attachmentName: String? = null,
    val attachmentType: String? = null, // "image" | "pdf" | "file"
    val attachmentUri: String? = null,
    val actionsJson: String? = null, // JSON list of NovaActionResult
    val webSourcesJson: String? = null, // JSON list of WebSource
    val usedWebSearch: Boolean = false,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fact: String,
    val category: String = "General", // Personal, Preference, Work, Goal, General
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val triggerAtMillis: Long,
    val hour: Int,
    val minute: Int,
    val isRepeatingDaily: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

data class NovaActionResult(
    val type: String, // "reminder" | "alarm" | "timer" | "volume" | "torch" | "setting" | "ringer" | "memory" | "web"
    val title: String,
    val subtitle: String,
    val success: Boolean = true,
    val relatedId: Long? = null,
)

data class WebSource(
    val title: String,
    val url: String,
    val snippet: String,
)

data class PendingAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val type: String, // "image" | "pdf" | "file"
    val sizeBytes: Long = 0L,
)
