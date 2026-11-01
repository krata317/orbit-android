package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.EventDao
import com.krata.orbit.data.local.toEntity
import com.krata.orbit.data.local.toEpochMillis
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Recurrence
import com.krata.orbit.domain.RecurrenceEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime

class EventRepository(
    private val dao: EventDao,
    private val notifier: DataChangeNotifier = DataChangeNotifier.NoOp
) {

    /**
     * Emits every event with its next pending occurrence. Recurring series that have already passed
     * are fast-forwarded once before the stream starts, so the UI never shows a stale occurrence.
     */
    fun observeEvents(): Flow<List<Event>> = flow {
        catchUp()
        emitAll(dao.observeAll().map { entities -> entities.map { it.toModel() } })
    }

    /** Advances any recurring series whose occurrence has already finished. Safe to call repeatedly. */
    suspend fun catchUp(now: LocalDateTime = LocalDateTime.now()) {
        val stale = dao.getAllOnce().map { it.toModel() }
            .filter { event ->
                event.isRecurring &&
                    !event.occurrence.plusMinutes(event.durationMinutes.toLong()).isAfter(now)
            }
        if (stale.isEmpty()) return
        var changed = false
        stale.forEach { event ->
            val next = RecurrenceEngine.advanceToNow(event, now)
            if (next != event.occurrence) {
                dao.advance(event.id, next.toEpochMillis())
                changed = true
            }
        }
        if (changed) notifier.onDataChanged()
    }

    suspend fun add(event: Event): Long {
        require(event.title.isNotBlank()) { "Event title must not be blank" }
        val id = dao.insert(event.toEntity())
        notifier.onDataChanged()
        return id
    }

    suspend fun update(event: Event) {
        require(event.title.isNotBlank()) { "Event title must not be blank" }
        dao.update(event.toEntity())
        notifier.onDataChanged()
    }

    /**
     * Marks the current occurrence done. Recurring series immediately move to their next
     * occurrence; one-off events stay in the list as completed so they can be reviewed.
     */
    suspend fun completeOccurrence(event: Event) {
        if (event.recurrence == Recurrence.NONE) {
            dao.update(event.copy(isCompleted = true).toEntity())
        } else {
            val next = RecurrenceEngine.following(event)
            dao.advance(event.id, next.toEpochMillis())
        }
        notifier.onDataChanged()
    }

    suspend fun reopen(event: Event) {
        dao.update(event.copy(isCompleted = false).toEntity())
        notifier.onDataChanged()
    }

    suspend fun delete(event: Event) {
        dao.delete(event.toEntity())
        notifier.onDataChanged()
    }

    /**
     * Bulk deletion. Reminder alarms for the removed events are cancelled automatically: the
     * coordinator reconciles its scheduled set against the live event list on every emission.
     */
    suspend fun deleteMany(ids: Collection<Long>): Int {
        if (ids.isEmpty()) return 0
        val removed = dao.deleteByIds(ids.toList())
        if (removed > 0) notifier.onDataChanged()
        return removed
    }
}
