package com.mynotes.app.data.db

import com.mynotes.app.data.model.ChecklistItem
import com.mynotes.app.data.model.NotePart
import com.mynotes.app.data.model.VoiceRecording
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object NoteMapper {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun toDomain(entity: NoteEntity): Note {
        val parts = runCatching {
            json.decodeFromString<List<NotePart>>(entity.partsJson)
        }.getOrDefault(emptyList())
        val items = runCatching {
            json.decodeFromString<List<ChecklistItem>>(entity.itemsJson)
        }.getOrDefault(emptyList())
        val recordings = runCatching {
            json.decodeFromString<List<VoiceRecording>>(entity.recordingsJson)
        }.getOrDefault(emptyList())

        val normalizedParts = if (parts.isEmpty() && entity.body.isNotEmpty()) {
            listOf(NotePart(type = "text", value = entity.body))
        } else {
            parts
        }

        return Note(
            id = entity.id,
            type = entity.type,
            title = entity.title,
            body = entity.body,
            parts = normalizedParts,
            items = items,
            recordings = recordings,
            isPinned = entity.isPinned,
            isArchived = entity.isArchived,
            deletedAt = entity.deletedAt,
            updatedAt = entity.updatedAt,
            createdAt = entity.createdAt,
            labelId = entity.labelId,
            colorKey = entity.colorKey,
            backgroundId = entity.backgroundId,
            reminderAt = entity.reminderAt,
            reminderRepeat = entity.reminderRepeat
        )
    }

    fun toEntity(note: Note): NoteEntity {
        return NoteEntity(
            id = note.id,
            type = note.type,
            title = note.title,
            body = note.body,
            partsJson = json.encodeToString(note.parts),
            itemsJson = json.encodeToString(note.items),
            recordingsJson = json.encodeToString(note.recordings),
            isPinned = note.isPinned,
            isArchived = note.isArchived,
            deletedAt = note.deletedAt,
            updatedAt = note.updatedAt,
            createdAt = note.createdAt,
            labelId = note.labelId,
            colorKey = note.colorKey,
            backgroundId = note.backgroundId,
            reminderAt = note.reminderAt,
            reminderRepeat = note.reminderRepeat
        )
    }
}
