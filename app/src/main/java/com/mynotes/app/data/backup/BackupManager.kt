package com.mynotes.app.data.backup

import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.model.ChecklistItem
import com.mynotes.app.data.model.NotePart
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.VoiceRecording
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class BackupImportResult(
    val notes: List<Note>,
    val labels: List<LabelEntity>
)

/**
 * Exports & imports JSON backups compatible with both:
 *  - Original notes.html backup format (v1: { app: "notes", v: 1, notes: [...], labels: [...] })
 *  - Extended native Android format (v2: includes voice recordings & reminders)
 */
object BackupManager {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        isLenient = true
    }

    private val VALID_COLORS = setOf("1", "2", "3", "4", "5", "6", "7", "8")
    private val VALID_WIDTHS = setOf(100, 60, 35)

    fun exportToJson(notes: List<Note>, labels: List<LabelEntity>): String {
        val root = buildJsonObject {
            put("app", "notes")
            put("v", 2)
            put("exportedAt", System.currentTimeMillis())
            put("labels", buildJsonArray {
                labels.forEach { label ->
                    add(buildJsonObject {
                        put("id", label.id)
                        put("name", label.name.take(30))
                    })
                }
            })
            put("notes", buildJsonArray {
                notes.forEach { note ->
                    add(buildJsonObject {
                        put("id", note.id)
                        put("type", note.type)
                        put("title", note.title)
                        put("body", note.body)
                        put("pin", note.isPinned)
                        put("arch", note.isArchived)
                        put("del", note.deletedAt)
                        put("t", note.updatedAt)
                        put("c", note.createdAt)
                        put("lab", note.labelId)
                        put("col", note.colorKey)
                        put("bg", note.backgroundId)
                        put("reminderAt", note.reminderAt)
                        put("items", buildJsonArray {
                            note.items.forEach { item ->
                                add(buildJsonObject {
                                    put("id", item.id)
                                    put("x", item.text)
                                    put("d", item.done)
                                })
                            }
                        })
                        if (note.parts.isNotEmpty()) {
                            put("parts", buildJsonArray {
                                note.parts.forEach { part ->
                                    add(buildJsonObject {
                                        put("t", part.type)
                                        if (part.type == "img") {
                                            put("src", part.src)
                                            put("w", part.widthPercent)
                                        } else {
                                            put("v", part.value)
                                        }
                                    })
                                }
                            })
                        }
                        if (note.recordings.isNotEmpty()) {
                            put("recordings", buildJsonArray {
                                note.recordings.forEach { rec ->
                                    add(buildJsonObject {
                                        put("id", rec.id)
                                        put("name", rec.name)
                                        put("filePath", rec.filePath)
                                        put("durationMs", rec.durationMs)
                                        put("createdAt", rec.createdAt)
                                        put("waveform", buildJsonArray {
                                            rec.waveform.forEach { add(JsonPrimitive(it)) }
                                        })
                                    })
                                }
                            })
                        }
                    })
                }
            })
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    fun parseBackupJson(raw: String): Result<BackupImportResult> = runCatching {
        val element = json.parseToJsonElement(raw)
        val notesArray: JsonArray
        val labelsArray: JsonArray?

        when (element) {
            is JsonArray -> {
                notesArray = element
                labelsArray = null
            }
            is JsonObject -> {
                notesArray = element["notes"]?.jsonArray
                    ?: throw IllegalArgumentException("Missing 'notes' array")
                labelsArray = element["labels"]?.jsonArray
            }
            else -> throw IllegalArgumentException("Invalid backup root")
        }

        val parsedLabels = labelsArray?.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.take(30)?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            LabelEntity(id = id, name = name)
        } ?: emptyList()

        val now = System.currentTimeMillis()
        val parsedNotes = notesArray.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val type = if (obj["type"]?.jsonPrimitive?.contentOrNull == "list") "list" else "text"
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: ""
            val body = obj["body"]?.jsonPrimitive?.contentOrNull ?: ""
            val isPinned = obj["pin"]?.jsonPrimitive?.booleanOrNull ?: false
            val isArchived = obj["arch"]?.jsonPrimitive?.booleanOrNull ?: false
            val deletedAt = obj["del"]?.jsonPrimitive?.longOrNull ?: 0L
            val updatedAt = obj["t"]?.jsonPrimitive?.longOrNull ?: now
            val createdAt = obj["c"]?.jsonPrimitive?.longOrNull ?: updatedAt
            val labelId = obj["lab"]?.jsonPrimitive?.contentOrNull ?: ""
            val rawCol = obj["col"]?.jsonPrimitive?.contentOrNull ?: ""
            val colorKey = if (rawCol in VALID_COLORS) rawCol else ""
            val backgroundId = obj["bg"]?.jsonPrimitive?.contentOrNull ?: ""
            val reminderAt = obj["reminderAt"]?.jsonPrimitive?.longOrNull ?: 0L

            val items = obj["items"]?.jsonArray?.mapNotNull { itemEl ->
                val io = itemEl as? JsonObject ?: return@mapNotNull null
                ChecklistItem(
                    id = io["id"]?.jsonPrimitive?.contentOrNull ?: java.util.UUID.randomUUID().toString(),
                    text = io["x"]?.jsonPrimitive?.contentOrNull ?: "",
                    done = io["d"]?.jsonPrimitive?.booleanOrNull ?: false
                )
            } ?: emptyList()

            val partsRaw = obj["parts"]?.jsonArray?.mapNotNull { partEl ->
                val po = partEl as? JsonObject ?: return@mapNotNull null
                if (po["t"]?.jsonPrimitive?.contentOrNull == "img") {
                    val src = po["src"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val w = po["w"]?.jsonPrimitive?.intOrNull ?: 100
                    NotePart(
                        type = "img",
                        src = src,
                        widthPercent = if (w in VALID_WIDTHS) w else 100
                    )
                } else {
                    NotePart(
                        type = "text",
                        value = po["v"]?.jsonPrimitive?.contentOrNull ?: ""
                    )
                }
            }

            val parts = if (!partsRaw.isNullOrEmpty()) {
                NoteUtils.normalizeParts(partsRaw)
            } else {
                listOf(NotePart(type = "text", value = body))
            }

            val recordings = obj["recordings"]?.jsonArray?.mapNotNull { recEl ->
                val ro = recEl as? JsonObject ?: return@mapNotNull null
                val filePath = ro["filePath"]?.jsonPrimitive?.contentOrNull ?: ""
                VoiceRecording(
                    id = ro["id"]?.jsonPrimitive?.contentOrNull ?: java.util.UUID.randomUUID().toString(),
                    name = ro["name"]?.jsonPrimitive?.contentOrNull ?: "",
                    filePath = filePath,
                    durationMs = ro["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
                    createdAt = ro["createdAt"]?.jsonPrimitive?.longOrNull ?: now,
                    waveform = ro["waveform"]?.jsonArray?.mapNotNull { it.jsonPrimitive.floatOrNull }
                        ?: emptyList()
                )
            } ?: emptyList()

            Note(
                id = id,
                type = type,
                title = title,
                body = if (type == "text") NoteUtils.bodyFromParts(parts) else body,
                parts = parts,
                items = items,
                recordings = recordings,
                isPinned = isPinned,
                isArchived = isArchived,
                deletedAt = deletedAt,
                updatedAt = updatedAt,
                createdAt = createdAt,
                labelId = labelId,
                colorKey = colorKey,
                backgroundId = backgroundId,
                reminderAt = reminderAt
            )
        }

        BackupImportResult(notes = parsedNotes, labels = parsedLabels)
    }
}
