package com.krata.orbit.data.local

import com.krata.orbit.data.local.entity.BudgetCategoryEntity
import com.krata.orbit.data.local.entity.BudgetMonthEntity
import com.krata.orbit.data.local.entity.EventEntity
import com.krata.orbit.data.local.entity.ExpenseEntity
import com.krata.orbit.data.local.entity.HabitEntity
import com.krata.orbit.data.local.entity.NoteEntity
import com.krata.orbit.data.local.entity.TaskEntity
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.CategoryIcon
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitFrequency
import com.krata.orbit.data.model.Money
import com.krata.orbit.data.model.Note
import com.krata.orbit.data.model.Recurrence
import com.krata.orbit.data.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// ── Time helpers ──────────────────────────────────────────────────────────────

internal fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

internal fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

internal fun LocalDateTime.toEpochMillis(): Long =
    atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun String.toIntList(): List<Int> =
    if (isBlank()) emptyList() else split(",").mapNotNull { it.trim().toIntOrNull() }

private fun List<Int>.toCsv(): String = joinToString(",")

// ── Tasks ─────────────────────────────────────────────────────────────────────

fun TaskEntity.toModel() = Task(
    id = id,
    title = title,
    notes = notes,
    isCompleted = isCompleted,
    isUrgent = isUrgent,
    dueDate = dueDateEpochDay?.let { LocalDate.ofEpochDay(it) },
    completedAt = completedAt,
    createdAt = createdAt,
    sortOrder = sortOrder
)

fun Task.toEntity() = TaskEntity(
    id = id,
    title = title.trim(),
    notes = notes,
    isCompleted = isCompleted,
    isUrgent = isUrgent,
    dueDateEpochDay = dueDate?.toEpochDay(),
    completedAt = completedAt,
    createdAt = createdAt,
    sortOrder = sortOrder
)

// ── Events ────────────────────────────────────────────────────────────────────

fun EventEntity.toModel() = Event(
    id = id,
    title = title,
    notes = notes,
    occurrence = occurrenceMillis.toLocalDateTime(),
    durationMinutes = durationMinutes,
    recurrence = runCatching { Recurrence.valueOf(recurrence) }.getOrDefault(Recurrence.NONE),
    weekday = weekday,
    monthDays = monthDays.toIntList(),
    isCompleted = isCompleted,
    seriesStart = seriesStartMillis.toLocalDateTime(),
    createdAt = createdAt
)

fun Event.toEntity() = EventEntity(
    id = id,
    title = title.trim(),
    notes = notes,
    occurrenceMillis = occurrence.toEpochMillis(),
    durationMinutes = durationMinutes,
    recurrence = recurrence.name,
    weekday = weekday,
    monthDays = monthDays.toCsv(),
    isCompleted = isCompleted,
    seriesStartMillis = seriesStart.toEpochMillis(),
    createdAt = createdAt
)

// ── Habits ────────────────────────────────────────────────────────────────────

fun HabitEntity.toModel(completedDates: Set<LocalDate> = emptySet()) = Habit(
    id = id,
    name = name,
    frequency = runCatching { HabitFrequency.valueOf(frequency) }.getOrDefault(HabitFrequency.DAILY),
    weekday = weekday,
    monthDays = monthDays.toIntList(),
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay),
    bestStreak = bestStreak,
    completedDates = completedDates
)

fun Habit.toEntity(existingId: Long = id) = HabitEntity(
    id = existingId,
    name = name.trim(),
    frequency = frequency.name,
    weekday = weekday,
    monthDays = monthDays.toCsv(),
    createdAtEpochDay = createdAt.toEpochDay(),
    bestStreak = bestStreak
)

// ── Budget ────────────────────────────────────────────────────────────────────

fun BudgetCategoryEntity.toModel() = BudgetCategory(
    id = id,
    name = name,
    icon = runCatching { CategoryIcon.valueOf(icon) }.getOrDefault(CategoryIcon.OTHER),
    sortOrder = sortOrder
)

fun BudgetCategory.toEntity() = BudgetCategoryEntity(
    id = id,
    name = name.trim(),
    icon = icon.name,
    sortOrder = sortOrder
)

fun ExpenseEntity.toModel(categoryName: String) = Expense(
    id = id,
    description = description,
    amount = Money(amountMinor),
    categoryId = categoryId,
    categoryName = categoryName,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = createdAt
)

fun Expense.toEntity() = ExpenseEntity(
    id = id,
    description = description.trim(),
    amountMinor = amount.minor,
    categoryId = categoryId,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt
)

// ── Notes ─────────────────────────────────────────────────────────────────────

fun NoteEntity.toModel() = Note(
    id = id,
    title = title,
    body = body,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun Note.toEntity() = NoteEntity(
    id = id,
    title = title.trim(),
    body = body,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)
