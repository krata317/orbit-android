package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.TaskDao
import com.krata.orbit.data.local.toEntity
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class TaskRepository(
    private val dao: TaskDao,
    private val notifier: DataChangeNotifier = DataChangeNotifier.NoOp
) {

    fun observeTasks(): Flow<List<Task>> =
        dao.observeAll().map { entities -> entities.map { it.toModel() } }

    suspend fun findTask(id: Long): Task? = dao.findById(id)?.toModel()

    /** Tasks that still need attention, used by the daily reminder notification. */
    suspend fun openTaskCount(): Int =
        observeTasks().first().count { !it.isCompleted }

    suspend fun add(
        title: String,
        notes: String = "",
        dueDate: LocalDate? = null,
        isUrgent: Boolean = false
    ): Long {
        require(title.isNotBlank()) { "Task title must not be blank" }
        val id = dao.insert(
            Task(
                title = title.trim(),
                notes = notes.trim(),
                dueDate = dueDate,
                isUrgent = isUrgent,
                sortOrder = dao.nextSortOrder()
            ).toEntity()
        )
        notifier.onDataChanged()
        return id
    }

    suspend fun update(task: Task) {
        require(task.title.isNotBlank()) { "Task title must not be blank" }
        dao.update(task.toEntity())
        notifier.onDataChanged()
    }

    suspend fun setCompleted(id: Long, completed: Boolean) {
        if (completed) dao.markCompleted(id, System.currentTimeMillis()) else dao.markOpen(id)
        notifier.onDataChanged()
    }

    suspend fun toggle(task: Task) = setCompleted(task.id, !task.isCompleted)

    suspend fun delete(task: Task) {
        dao.delete(task.toEntity())
        notifier.onDataChanged()
    }

    /** Bulk deletion used by the selection mode. Returns how many rows were removed. */
    suspend fun deleteMany(ids: Collection<Long>): Int {
        if (ids.isEmpty()) return 0
        val removed = dao.deleteByIds(ids.toList())
        if (removed > 0) notifier.onDataChanged()
        return removed
    }

    suspend fun deleteCompleted(): Int {
        val removed = dao.deleteCompleted()
        if (removed > 0) notifier.onDataChanged()
        return removed
    }
}
