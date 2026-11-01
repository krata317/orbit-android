package com.krata.orbit.ui.forms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitFrequency
import com.krata.orbit.data.model.Money
import com.krata.orbit.data.model.Recurrence
import com.krata.orbit.data.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Editable state for the task form. Kept separate from the UI so the same fields can be hosted in a
 * bottom sheet on a tab or in the widget's quick-add activity.
 */
@Stable
class TaskFormState(private val existing: Task?) {
    var title by mutableStateOf(existing?.title.orEmpty())
    var notes by mutableStateOf(existing?.notes.orEmpty())
    var isUrgent by mutableStateOf(existing?.isUrgent ?: false)
    var hasDueDate by mutableStateOf(existing?.dueDate != null)
    var dueDate by mutableStateOf(existing?.dueDate ?: LocalDate.now())

    val isValid: Boolean get() = title.isNotBlank()

    fun build(): Task = Task(
        id = existing?.id ?: 0L,
        title = title.trim(),
        notes = notes.trim(),
        isCompleted = existing?.isCompleted ?: false,
        isUrgent = isUrgent,
        dueDate = if (hasDueDate) dueDate else null,
        completedAt = existing?.completedAt,
        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        sortOrder = existing?.sortOrder ?: 0
    )
}

@Composable
fun rememberTaskFormState(existing: Task? = null): TaskFormState =
    remember(existing?.id, existing?.title) { TaskFormState(existing) }

@Stable
class EventFormState(private val existing: Event?) {
    private val initial: LocalDateTime = existing?.occurrence ?: defaultStart()

    var title by mutableStateOf(existing?.title.orEmpty())
    var notes by mutableStateOf(existing?.notes.orEmpty())
    var date by mutableStateOf(initial.toLocalDate())
    var time by mutableStateOf(initial.toLocalTime())
    var durationMinutes by mutableStateOf(existing?.durationMinutes ?: 60)
    var recurrence by mutableStateOf(existing?.recurrence ?: Recurrence.NONE)
    var weekday by mutableStateOf(
        existing?.weekday?.takeIf { it in 1..7 } ?: initial.dayOfWeek.value
    )
    var monthDays by mutableStateOf(existing?.monthDays.orEmpty())

    val isValid: Boolean get() = title.isNotBlank()

    fun build(): Event {
        val occurrence = LocalDateTime.of(date, time)
        return Event(
            id = existing?.id ?: 0L,
            title = title.trim(),
            notes = notes.trim(),
            occurrence = occurrence,
            durationMinutes = durationMinutes,
            recurrence = recurrence,
            weekday = if (recurrence == Recurrence.WEEKLY) weekday else -1,
            monthDays = if (recurrence == Recurrence.MONTHLY) monthDays else emptyList(),
            isCompleted = existing?.isCompleted ?: false,
            seriesStart = existing?.seriesStart ?: occurrence,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
    }

    fun toggleMonthDay(day: Int) {
        monthDays = if (day in monthDays) monthDays - day else (monthDays + day).sorted()
    }

    private fun defaultStart(): LocalDateTime {
        val now = LocalDateTime.now().plusHours(1)
        return now.withMinute(0).withSecond(0).withNano(0)
    }
}

@Composable
fun rememberEventFormState(existing: Event? = null): EventFormState =
    remember(existing?.id, existing?.occurrence) { EventFormState(existing) }

@Stable
class HabitFormState(private val existing: Habit?) {
    var name by mutableStateOf(existing?.name.orEmpty())
    var frequency by mutableStateOf(existing?.frequency ?: HabitFrequency.DAILY)
    var weekday by mutableStateOf(existing?.weekday?.takeIf { it in 1..7 } ?: LocalDate.now().dayOfWeek.value)
    var monthDays by mutableStateOf(existing?.monthDays.orEmpty())

    val isValid: Boolean get() = name.isNotBlank()

    fun build(): Habit = Habit(
        id = existing?.id ?: 0L,
        name = name.trim(),
        frequency = frequency,
        weekday = if (frequency == HabitFrequency.WEEKLY) weekday else -1,
        monthDays = if (frequency == HabitFrequency.MONTHLY) monthDays else emptyList(),
        createdAt = existing?.createdAt ?: LocalDate.now(),
        bestStreak = existing?.bestStreak ?: 0,
        completedDates = existing?.completedDates.orEmpty()
    )

    fun toggleMonthDay(day: Int) {
        monthDays = if (day in monthDays) monthDays - day else (monthDays + day).sorted()
    }
}

@Composable
fun rememberHabitFormState(existing: Habit? = null): HabitFormState =
    remember(existing?.id, existing?.name) { HabitFormState(existing) }

@Stable
class ExpenseFormState(
    private val existing: Expense?,
    defaultCategoryId: Long?,
    private val today: LocalDate = LocalDate.now()
) {
    var description by mutableStateOf(existing?.description.orEmpty())
    var amountText by mutableStateOf(
        existing?.amount?.let { if (it.minor % 100L == 0L) (it.minor / 100).toString() else it.major.toString() }
            .orEmpty()
    )
    var categoryId by mutableStateOf(existing?.categoryId ?: defaultCategoryId)
    var date by mutableStateOf(existing?.date ?: today)

    val amount: Money? get() = Money.parse(amountText)
    val isValid: Boolean get() = description.isNotBlank() && (amount?.minor ?: 0L) > 0L

    fun build(): Expense = Expense(
        id = existing?.id ?: 0L,
        description = description.trim(),
        amount = amount ?: Money.Zero,
        categoryId = categoryId,
        categoryName = existing?.categoryName.orEmpty(),
        date = date,
        createdAt = existing?.createdAt ?: System.currentTimeMillis()
    )
}

@Composable
fun rememberExpenseFormState(
    existing: Expense? = null,
    defaultCategoryId: Long? = null
): ExpenseFormState = remember(existing?.id, defaultCategoryId) {
    ExpenseFormState(existing, defaultCategoryId)
}
