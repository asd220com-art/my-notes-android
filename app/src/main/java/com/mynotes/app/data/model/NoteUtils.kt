package com.mynotes.app.data.model

/**
 * Pure helper utilities for note text, normalization, sorting, and filtering.
 * Separated so they can be cleanly unit tested without Android dependencies.
 */
object NoteUtils {
    const val TRASH_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L

    fun normalizeParts(parts: List<NotePart>): List<NotePart> {
        val out = mutableListOf<NotePart>()
        for (p in parts) {
            val last = out.lastOrNull()
            if (p.type == "text" && last?.type == "text") {
                val merged = when {
                    last.value.isNotEmpty() && p.value.isNotEmpty() -> "${last.value}\n${p.value}"
                    else -> last.value + p.value
                }
                out[out.lastIndex] = last.copy(value = merged)
            } else if (p.type == "img" && last?.type == "img") {
                out.add(NotePart(type = "text", value = ""))
                out.add(p)
            } else {
                out.add(p)
            }
        }
        if (out.isEmpty() || out.first().type != "text") {
            out.add(0, NotePart(type = "text", value = ""))
        }
        if (out.last().type != "text") {
            out.add(NotePart(type = "text", value = ""))
        }
        return out
    }

    fun bodyFromParts(parts: List<NotePart>): String {
        return parts.filter { it.type == "text" }.joinToString("\n") { it.value }
    }

    fun isNoteEmpty(
        title: String,
        parts: List<NotePart>,
        items: List<ChecklistItem>,
        recordings: List<VoiceRecording>
    ): Boolean {
        return title.isBlank() &&
            parts.none { (it.type == "text" && it.value.isNotBlank()) || (it.type == "img" && it.src.isNotBlank()) } &&
            items.none { it.text.isNotBlank() } &&
            recordings.isEmpty()
    }

    fun wordCount(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).size
    }

    fun charCount(text: String): Int {
        return text.replace(Regex("\\s"), "").length
    }

    fun formatShareText(
        title: String,
        type: String,
        body: String,
        items: List<ChecklistItem>
    ): String {
        val content = if (type == "list") {
            items.filter { it.text.isNotBlank() }
                .joinToString("\n") { (if (it.done) "☑ " else "☐ ") + it.text }
        } else {
            body
        }
        return buildString {
            if (title.isNotBlank()) {
                append(title.trim())
                if (content.isNotBlank()) append("\n\n")
            }
            append(content)
        }.trim()
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    fun insertPartAt(
        parts: List<NotePart>,
        part: NotePart,
        targetIndex: Int,
        cursorPos: Int
    ): List<NotePart> {
        val safeParts = normalizeParts(parts)
        var ti = targetIndex.coerceIn(0, safeParts.lastIndex)
        var tx = safeParts[ti]
        if (tx.type != "text") {
            ti = safeParts.lastIndex
            tx = safeParts[ti]
        }
        val pos = cursorPos.coerceIn(0, tx.value.length)
        val out = mutableListOf<NotePart>()
        safeParts.forEachIndexed { idx, p ->
            if (idx == ti) {
                out.add(NotePart(type = "text", value = tx.value.substring(0, pos)))
                out.add(part)
                out.add(NotePart(type = "text", value = tx.value.substring(pos)))
            } else {
                out.add(p)
            }
        }
        return normalizeParts(out)
    }
}
