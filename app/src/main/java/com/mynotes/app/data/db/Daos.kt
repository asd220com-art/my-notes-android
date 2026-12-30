package com.mynotes.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE reminderAt > :now AND deletedAt = 0")
    suspend fun getUpcomingReminders(now: Long): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notes WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM notes WHERE deletedAt > 0")
    suspend fun emptyTrash()

    @Query("DELETE FROM notes WHERE deletedAt > 0 AND deletedAt < :threshold")
    suspend fun purgeOldTrash(threshold: Long)

    @Query("UPDATE notes SET labelId = '' WHERE labelId = :labelId")
    suspend fun clearLabelFromNotes(labelId: String)

    @Query("UPDATE notes SET labelId = :labelId WHERE id IN (:ids)")
    suspend fun setLabelForNotes(ids: List<String>, labelId: String)

    @Query("UPDATE notes SET colorKey = :colorKey WHERE id IN (:ids)")
    suspend fun setColorForNotes(ids: List<String>, colorKey: String)

    @Query("UPDATE notes SET isArchived = :archived, isPinned = 0 WHERE id IN (:ids)")
    suspend fun setArchivedForNotes(ids: List<String>, archived: Boolean)

    @Query("UPDATE notes SET deletedAt = :deletedAt, isPinned = 0 WHERE id IN (:ids)")
    suspend fun setDeletedAtForNotes(ids: List<String>, deletedAt: Long)

    @Query("UPDATE notes SET reminderAt = :reminderAt, reminderRepeat = :repeat WHERE id = :id")
    suspend fun setReminder(id: String, reminderAt: Long, repeat: String = "none")
}

@Dao
interface LabelDao {
    @Query("SELECT * FROM labels ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM labels ORDER BY createdAt ASC")
    suspend fun getAll(): List<LabelEntity>

    @Query("SELECT * FROM labels WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LabelEntity?

    @Query("SELECT * FROM labels WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): LabelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(label: LabelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(labels: List<LabelEntity>)

    @Query("DELETE FROM labels WHERE id = :id")
    suspend fun deleteById(id: String)
}
