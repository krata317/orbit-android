package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.NoteDao
import com.krata.orbit.data.local.entity.NoteEntity
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.Note
import com.krata.orbit.util.NoteTrash
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Single source of truth for notes. Active notes and the recycle bin are separate flows; deleted
 * notes are kept for [NoteTrash.RETENTION_DAYS] days and then purged automatically.
 */
class NoteRepository(private val dao: NoteDao) {

    fun observeActive(): Flow<List<Note>> =
        dao.observeActive().map { entities -> entities.map { it.toModel() } }

    fun observeTrash(): Flow<List<Note>> =
        dao.observeTrash().map { entities -> entities.map { it.toModel() } }

    suspend fun find(id: Long): Note? = dao.findById(id)?.toModel()

    /**
     * Creates a new note when [id] is null/0 or updates the existing one. A note always keeps a
     * non-blank body (enforced by the editor), while the title is optional.
     */
    suspend fun save(id: Long?, title: String, body: String): Long {
        val now = System.currentTimeMillis()
        val trimmedTitle = title.trim()
        val existing = if (id != null && id > 0L) dao.findById(id) else null
        return if (existing == null) {
            dao.insert(
                NoteEntity(
                    title = trimmedTitle,
                    body = body,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } else {
            dao.update(existing.copy(title = trimmedTitle, body = body, updatedAt = now))
            existing.id
        }
    }

    suspend fun moveToTrash(id: Long) {
        dao.moveToTrash(id, System.currentTimeMillis())
    }

    suspend fun restore(id: Long) {
        dao.restore(id)
    }

    suspend fun deleteForever(id: Long) {
        dao.deleteById(id)
    }

    /** Moves several notes to the recycle bin in one pass; returns how many were moved. */
    suspend fun moveToTrash(ids: Collection<Long>): Int =
        if (ids.isEmpty()) 0 else dao.moveToTrashMany(ids.toList(), System.currentTimeMillis())

    /** Restores several notes from the recycle bin; returns how many were restored. */
    suspend fun restore(ids: Collection<Long>): Int =
        if (ids.isEmpty()) 0 else dao.restoreMany(ids.toList())

    /** Permanently deletes several trashed notes; returns how many were removed. */
    suspend fun deleteForever(ids: Collection<Long>): Int =
        if (ids.isEmpty()) 0 else dao.deleteByIds(ids.toList())

    /** Permanently removes notes that have been in the recycle bin for seven days. */
    suspend fun purgeExpired(now: Long = System.currentTimeMillis()): Int =
        dao.purgeDeletedBefore(now - NoteTrash.RETENTION_DAYS * NoteTrash.DAY_MILLIS)
}
