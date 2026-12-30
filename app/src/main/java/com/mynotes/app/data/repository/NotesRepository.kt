package com.mynotes.app.data.repository

import com.mynotes.app.data.backup.BackupImportResult
import com.mynotes.app.data.backup.BackupManager
import com.mynotes.app.data.db.AppDatabase
import com.mynotes.app.data.db.LabelEntity
import com.mynotes.app.data.db.Note
import com.mynotes.app.data.db.NoteMapper
import com.mynotes.app.data.model.NoteUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class NotesRepository(private val database: AppDatabase) {
    private val noteDao = database.noteDao()
    private val labelDao = database.labelDao()

    val notesFlow: Flow<List<Note>> = noteDao.observeAll().map { list ->
        list.map(NoteMapper::toDomain)
    }

    val labelsFlow: Flow<List<LabelEntity>> = labelDao.observeAll()

    suspend fun getAllNotes(): List<Note> = noteDao.getAll().map(NoteMapper::toDomain)

    suspend fun getNoteById(id: String): Note? = noteDao.getById(id)?.let(NoteMapper::toDomain)

    suspend fun getUpcomingReminders(now: Long = System.currentTimeMillis()): List<Note> =
        noteDao.getUpcomingReminders(now).map(NoteMapper::toDomain)

    suspend fun upsertNote(note: Note) {
        noteDao.upsert(NoteMapper.toEntity(note))
    }

    suspend fun deleteNoteForever(id: String) {
        noteDao.deleteById(id)
    }

    suspend fun deleteNotesForever(ids: List<String>) {
        if (ids.isNotEmpty()) noteDao.deleteByIds(ids)
    }

    suspend fun moveToTrash(ids: List<String>) {
        if (ids.isNotEmpty()) noteDao.setDeletedAtForNotes(ids, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(ids: List<String>) {
        if (ids.isNotEmpty()) noteDao.setDeletedAtForNotes(ids, 0L)
    }

    suspend fun setArchived(ids: List<String>, archived: Boolean) {
        if (ids.isNotEmpty()) noteDao.setArchivedForNotes(ids, archived)
    }

    suspend fun setColor(ids: List<String>, colorKey: String) {
        if (ids.isNotEmpty()) noteDao.setColorForNotes(ids, colorKey)
    }

    suspend fun setLabel(ids: List<String>, labelId: String) {
        if (ids.isNotEmpty()) noteDao.setLabelForNotes(ids, labelId)
    }

    suspend fun setReminder(id: String, reminderAt: Long, repeat: String = "none") {
        noteDao.setReminder(id, reminderAt, repeat)
    }

    suspend fun emptyTrash() {
        noteDao.emptyTrash()
    }

    suspend fun purgeExpiredTrash() {
        val threshold = System.currentTimeMillis() - NoteUtils.TRASH_RETENTION_MS
        noteDao.purgeOldTrash(threshold)
    }

    suspend fun addLabel(rawName: String): LabelEntity? {
        val name = rawName.trim().take(30)
        if (name.isEmpty()) return null
        val existing = labelDao.getByName(name)
        if (existing != null) return existing
        val label = LabelEntity(id = UUID.randomUUID().toString().take(12), name = name)
        labelDao.upsert(label)
        return label
    }

    suspend fun renameLabel(label: LabelEntity, newName: String) {
        val clean = newName.trim().take(30)
        if (clean.isEmpty()) return
        labelDao.upsert(label.copy(name = clean))
    }

    suspend fun deleteLabel(labelId: String) {
        noteDao.clearLabelFromNotes(labelId)
        labelDao.deleteById(labelId)
    }

    suspend fun exportBackupJson(): String {
        val notes = getAllNotes()
        val labels = labelDao.getAll()
        return BackupManager.exportToJson(notes, labels)
    }

    suspend fun importBackupJson(raw: String): Result<Int> {
        val parsed: BackupImportResult = BackupManager.parseBackupJson(raw).getOrElse {
            return Result.failure(it)
        }
        val existingLabels = labelDao.getAll().associateBy { it.id }
        val newLabels = parsed.labels.filter { it.id !in existingLabels }
        if (newLabels.isNotEmpty()) {
            labelDao.upsertAll(newLabels)
        }

        val existingNotes = noteDao.getAll().associateBy { it.id }
        var importedCount = 0
        val toUpsert = mutableListOf<Note>()
        for (note in parsed.notes) {
            val old = existingNotes[note.id]
            if (old == null || note.updatedAt > old.updatedAt) {
                toUpsert.add(note)
                importedCount++
            }
        }
        if (toUpsert.isNotEmpty()) {
            noteDao.upsertAll(toUpsert.map(NoteMapper::toEntity))
        }
        return Result.success(importedCount)
    }
}
