package com.mynotes.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ChecklistItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String = "",
    val done: Boolean = false
)

@Serializable
data class NotePart(
    val type: String = "text", // "text" | "img"
    val value: String = "",    // text content when type == "text"
    val src: String = "",      // local file path or URI when type == "img"
    val widthPercent: Int = 100 // 100 | 60 | 35
)

@Serializable
data class VoiceRecording(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val filePath: String = "",
    val durationMs: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val waveform: List<Float> = emptyList()
)

enum class NoteType(val value: String) {
    TEXT("text"),
    LIST("list");

    companion object {
        fun from(raw: String): NoteType = if (raw == "list") LIST else TEXT
    }
}

enum class NoteSection {
    HOME,
    ARCHIVE,
    TRASH,
    LABEL
}

enum class SortOrder(val key: String) {
    MODIFIED("mod"),
    OLDEST("old"),
    NAME("name"),
    CREATED("new");

    companion object {
        fun from(raw: String): SortOrder = entries.find { it.key == raw } ?: MODIFIED
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun from(raw: String): ThemeMode = entries.find { it.key == raw } ?: DARK
    }
}

enum class LightTone(val key: String) {
    PAPER("paper"),
    WHITE("white");

    companion object {
        fun from(raw: String): LightTone = entries.find { it.key == raw } ?: PAPER
    }
}

enum class DarkTone(val key: String) {
    GRAY("gray"),
    BLACK("black");

    companion object {
        fun from(raw: String): DarkTone = entries.find { it.key == raw } ?: GRAY
    }
}

enum class ViewMode(val key: String) {
    GRID("grid"),
    LIST("list");

    companion object {
        fun from(raw: String): ViewMode = entries.find { it.key == raw } ?: GRID
    }
}

enum class AppLanguage(val key: String) {
    SYSTEM("system"),
    AR("ar"),
    EN("en");

    companion object {
        fun from(raw: String): AppLanguage = entries.find { it.key == raw } ?: AR
    }
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val lightTone: LightTone = LightTone.PAPER,
    val darkTone: DarkTone = DarkTone.GRAY,
    val fontSizeSp: Int = 16,
    val viewMode: ViewMode = ViewMode.GRID,
    val sortOrder: SortOrder = SortOrder.MODIFIED,
    val confirmExit: Boolean = false,
    val lockPinHash: String = ""
) {
    val isLockedEnabled: Boolean get() = lockPinHash.isNotEmpty()
}
