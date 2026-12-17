package com.krata.orbit.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ── Tasks ─────────────────────────────────────────────────────────────────────

@Entity(
    tableName = "tasks",
    indices = [Index("isCompleted"), Index("dueDateEpochDay")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isUrgent: Boolean = false,
    /** `LocalDate.toEpochDay()`; `null` means "no date — show in today's list". */
    val dueDateEpochDay: Long? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

// ── Events ────────────────────────────────────────────────────────────────────

@Entity(
    tableName = "events",
    indices = [Index("occurrenceMillis")]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    /** Next pending occurrence, epoch millis in the device time zone. */
    val occurrenceMillis: Long,
    val durationMinutes: Int = 60,
    /** [com.krata.orbit.data.model.Recurrence] name. */
    val recurrence: String = "NONE",
    /** ISO weekday 1..7 for WEEKLY rules, -1 otherwise. */
    val weekday: Int = -1,
    /** Comma separated days of month for MONTHLY rules. */
    val monthDays: String = "",
    val isCompleted: Boolean = false,
    val seriesStartMillis: Long = occurrenceMillis,
    val createdAt: Long = System.currentTimeMillis()
)

// ── Habits ────────────────────────────────────────────────────────────────────

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** [com.krata.orbit.data.model.HabitFrequency] name. */
    val frequency: String = "DAILY",
    val weekday: Int = -1,
    val monthDays: String = "",
    val createdAtEpochDay: Long,
    /** All-time best streak, kept denormalised so history can be trimmed. */
    val bestStreak: Int = 0
)

@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "dateEpochDay"],
    indices = [Index("dateEpochDay")],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitCompletionEntity(
    val habitId: Long,
    val dateEpochDay: Long
)

/**
 * A milestone a habit has unlocked. The composite key guarantees one row per (habit, threshold),
 * which is what makes duplicate celebrations impossible.
 */
@Entity(
    tableName = "habit_milestones",
    primaryKeys = ["habitId", "days"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitMilestoneEntity(
    val habitId: Long,
    val days: Int,
    /** Date the streak first reached [days]. */
    val achievedOnEpochDay: Long
)

// ── Budget ────────────────────────────────────────────────────────────────────

@Entity(tableName = "budget_months")
data class BudgetMonthEntity(
    /** `YYYY-MM` */
    @PrimaryKey val monthKey: String,
    val amountMinor: Long
)

@Entity(tableName = "budget_categories")
data class BudgetCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val icon: String = "OTHER",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "expenses",
    indices = [Index("dateEpochDay"), Index("categoryId")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val description: String,
    val amountMinor: Long,
    val categoryId: Long?,
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis()
)

// ── Notes ─────────────────────────────────────────────────────────────────────

@Entity(
    tableName = "notes",
    indices = [Index("deletedAt"), Index("updatedAt")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    /** Rich-text body encoded with [com.krata.orbit.util.NoteBodyCodec]. */
    val body: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** When non-null the note is in the recycle bin; purged after seven days. */
    val deletedAt: Long? = null
)
