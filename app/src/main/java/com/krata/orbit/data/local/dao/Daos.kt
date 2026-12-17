package com.krata.orbit.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.krata.orbit.data.local.entity.BudgetCategoryEntity
import com.krata.orbit.data.local.entity.BudgetMonthEntity
import com.krata.orbit.data.local.entity.EventEntity
import com.krata.orbit.data.local.entity.ExpenseEntity
import com.krata.orbit.data.local.entity.HabitCompletionEntity
import com.krata.orbit.data.local.entity.HabitEntity
import com.krata.orbit.data.local.entity.HabitMilestoneEntity
import com.krata.orbit.data.local.entity.NoteEntity
import com.krata.orbit.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

// ── Tasks ─────────────────────────────────────────────────────────────────────

@Dao
interface TaskDao {

    @Query(
        """
        SELECT * FROM tasks
        ORDER BY isCompleted ASC,
                 isUrgent DESC,
                 CASE WHEN dueDateEpochDay IS NULL THEN 0 ELSE 1 END ASC,
                 dueDateEpochDay ASC,
                 sortOrder ASC,
                 createdAt ASC
        """
    )
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun findById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun deleteCompleted(): Int

    @Query("UPDATE tasks SET isCompleted = 1, completedAt = :at WHERE id = :id")
    suspend fun markCompleted(id: Long, at: Long)

    @Query("UPDATE tasks SET isCompleted = 0, completedAt = NULL WHERE id = :id")
    suspend fun markOpen(id: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM tasks")
    suspend fun nextSortOrder(): Int
}

// ── Events ────────────────────────────────────────────────────────────────────

@Dao
interface EventDao {

    @Query("SELECT * FROM events ORDER BY occurrenceMillis ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events")
    suspend fun getAllOnce(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Delete
    suspend fun delete(event: EventEntity)

    @Query("DELETE FROM events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("UPDATE events SET occurrenceMillis = :occurrenceMillis, isCompleted = 0 WHERE id = :id")
    suspend fun advance(id: Long, occurrenceMillis: Long)
}

// ── Habits ────────────────────────────────────────────────────────────────────

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits ORDER BY name COLLATE NOCASE ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_completions")
    fun observeCompletions(): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun findById(id: Long): HabitEntity?

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId")
    suspend fun completionsFor(habitId: Long): List<HabitCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Delete
    suspend fun delete(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: HabitCompletionEntity)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND dateEpochDay = :epochDay")
    suspend fun deleteCompletion(habitId: Long, epochDay: Long)

    @Query("UPDATE habits SET bestStreak = :value WHERE id = :id")
    suspend fun setBestStreak(id: Long, value: Int)

    @Query("SELECT * FROM habit_milestones WHERE habitId = :habitId ORDER BY days ASC")
    fun observeMilestones(habitId: Long): Flow<List<HabitMilestoneEntity>>

    @Query("SELECT * FROM habit_milestones WHERE habitId = :habitId ORDER BY days ASC")
    suspend fun milestonesFor(habitId: Long): List<HabitMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMilestones(milestones: List<HabitMilestoneEntity>)

    @Query("DELETE FROM habit_milestones WHERE habitId = :habitId")
    suspend fun deleteMilestones(habitId: Long)
}

// ── Budget ────────────────────────────────────────────────────────────────────

@Dao
interface BudgetDao {

    @Query("SELECT * FROM budget_months WHERE monthKey = :monthKey")
    fun observeMonth(monthKey: String): Flow<BudgetMonthEntity?>

    @Query("SELECT * FROM budget_months WHERE monthKey = :monthKey")
    suspend fun findMonth(monthKey: String): BudgetMonthEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonth(month: BudgetMonthEntity)

    @Query("SELECT * FROM budget_categories ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<BudgetCategoryEntity>>

    @Query("SELECT name FROM budget_categories")
    suspend fun categoryNames(): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: BudgetCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategories(categories: List<BudgetCategoryEntity>)

    @Query("DELETE FROM budget_categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM budget_categories")
    suspend fun nextCategorySortOrder(): Int

    @Query("SELECT * FROM expenses WHERE dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeExpensesBetween(fromEpochDay: Long, toEpochDay: Long): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM expenses WHERE dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay")
    suspend fun sumBetween(fromEpochDay: Long, toEpochDay: Long): Long
}

// ── Notes ─────────────────────────────────────────────────────────────────────

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY updatedAt DESC, id DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC, id DESC")
    fun observeTrash(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun findById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("UPDATE notes SET deletedAt = :at WHERE id = :id")
    suspend fun moveToTrash(id: Long, at: Long)

    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE notes SET deletedAt = :at WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun moveToTrashMany(ids: List<Long>, at: Long): Int

    @Query("UPDATE notes SET deletedAt = NULL WHERE id IN (:ids) AND deletedAt IS NOT NULL")
    suspend fun restoreMany(ids: List<Long>): Int

    @Query("DELETE FROM notes WHERE id IN (:ids) AND deletedAt IS NOT NULL")
    suspend fun deleteByIds(ids: List<Long>): Int

    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoff")
    suspend fun purgeDeletedBefore(cutoff: Long): Int

}
