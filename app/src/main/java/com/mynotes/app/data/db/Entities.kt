package com.mynotes.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mynotes.app.data.model.ChecklistItem
import com.mynotes.app.data.model.NotePart
import com.mynotes.app.data.model.VoiceRecording

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey
    val id: String,
    val type: String = "text", // "text" | "list"
    val title: String = "",
    val body: String = "",
    val partsJson: String = "[]",
    val itemsJson: String = "[]",
    val recordingsJson: String = "[]",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val deletedAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val labelId: String = "",
    val colorKey: String = "", // "" or "1".."8"
    val backgroundId: String = "", // "" or bg preset id
    val reminderAt: Long = 0L,
    val reminderRepeat: String = "none" // "none" | "daily" | "weekly" | "monthly"
)

@Entity(tableName = "labels")
data class LabelEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class Note(
    val id: String,
    val type: String = "text",
    val title: String = "",
    val body: String = "",
    val parts: List<NotePart> = emptyList(),
    val items: List<ChecklistItem> = emptyList(),
    val recordings: List<VoiceRecording> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val deletedAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val labelId: String = "",
    val colorKey: String = "",
    val backgroundId: String = "",
    val reminderAt: Long = 0L,
    val reminderRepeat: String = "none"
) {
    val firstImagePath: String?
        get() = parts.firstOrNull { it.type == "img" && it.src.isNotBlank() }?.src

    val isTrashed: Boolean get() = deletedAt > 0L

    fun searchableText(): String {
        val itemsText = items.joinToString(" ") { it.text }
        val recsText = recordings.joinToString(" ") { it.name }
        return "$title $body $itemsText $recsText".lowercase()
    }
}
