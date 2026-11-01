package com.krata.orbit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.MilestoneCelebration
import com.krata.orbit.data.model.Money
import com.krata.orbit.data.model.Task
import com.krata.orbit.domain.HabitSchedule
import com.krata.orbit.util.todayFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HomeUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val openTasks: List<Task> = emptyList(),
    val completedToday: List<Task> = emptyList(),
    val habitsToday: List<HabitCardState> = emptyList(),
    val upcomingEvents: List<Event> = emptyList(),
    val monthSpent: Money = Money.Zero,
    val monthBudget: Money = Money.Zero,
    val categories: List<com.krata.orbit.data.model.BudgetCategory> = emptyList()
) {
    val totalTasks: Int get() = openTasks.size + completedToday.size
    val doneTasks: Int get() = completedToday.size
    val progress: Float get() = if (totalTasks == 0) 0f else doneTasks.toFloat() / totalTasks
    val overdueTasks: Int get() = openTasks.count { it.isOverdue(today) }
    val habitsDone: Int get() = habitsToday.count { it.completedToday }
    val habitsTotal: Int get() = habitsToday.size
    val isAllClear: Boolean get() = totalTasks > 0 && doneTasks == totalTasks
}

data class HabitCardState(
    val habit: Habit,
    val streak: Int,
    val completedToday: Boolean
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    /** Milestones unlocked from the dashboard are celebrated the same way as on the Habits tab. */
    private val _celebrations = MutableSharedFlow<MilestoneCelebration>(extraBufferCapacity = 1)
    val celebrations: SharedFlow<MilestoneCelebration> = _celebrations.asSharedFlow()

    private val tasks = container.taskRepository.observeTasks()
    private val habits = container.habitRepository.observeHabits()
    private val events = container.eventRepository.observeEvents()
    private val budget = container.budgetRepository.observeMonth(YearMonth.now())
    private val categories = container.budgetRepository.observeCategories()

    val uiState: StateFlow<HomeUiState> = combine(
        combine(tasks, habits, events) { taskList, habitList, eventList ->
            Triple(taskList, habitList, eventList)
        },
        budget,
        categories,
        todayFlow()
    ) { (taskList, habitList, eventList), month, categoryList, today ->
        val relevant = taskList.filter { task ->
            task.dueDate == null || !task.dueDate.isAfter(today)
        }
        val open = relevant.filter { !it.isCompleted }
        val completedToday = taskList.filter { task ->
            task.isCompleted && task.completedAt?.let { millisToDate(it) } == today
        }

        val habitsToday = habitList
            .filter { HabitSchedule.isScheduled(it, today) }
            .map { habit ->
                HabitCardState(
                    habit = habit,
                    streak = HabitSchedule.currentStreak(habit, today),
                    completedToday = habit.isCompletedOn(today)
                )
            }
            .sortedWith(compareBy({ it.completedToday }, { it.habit.name.lowercase() }))

        val upcoming = eventList
            .filter { !it.isCompleted && !it.occurrence.isBefore(today.atStartOfDay()) }
            .sortedBy { it.occurrence }
            .take(3)

        HomeUiState(
            isLoading = false,
            today = today,
            openTasks = open,
            completedToday = completedToday,
            habitsToday = habitsToday,
            upcomingEvents = upcoming,
            monthSpent = month.spent,
            monthBudget = month.amount,
            categories = categoryList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun addTask(task: Task) = viewModelScope.launch {
        container.taskRepository.add(
            title = task.title,
            notes = task.notes,
            dueDate = task.dueDate,
            isUrgent = task.isUrgent
        )
    }

    fun updateTask(task: Task) = viewModelScope.launch {
        container.taskRepository.update(task)
    }

    fun toggleTask(task: Task) = viewModelScope.launch {
        container.taskRepository.toggle(task)
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        container.taskRepository.delete(task)
    }

    /** Bulk deletion from selection mode; returns how many rows were removed. */
    fun deleteTasks(ids: Collection<Long>, onResult: (Int) -> Unit = {}) = viewModelScope.launch {
        onResult(container.taskRepository.deleteMany(ids))
    }

    fun addHabit(habit: Habit) = viewModelScope.launch {
        container.habitRepository.add(habit)
    }

    fun toggleHabit(habit: Habit, today: LocalDate) = viewModelScope.launch {
        container.habitRepository.toggle(habit, today)?.let { _celebrations.emit(it) }
    }

    fun addEvent(event: Event) = viewModelScope.launch {
        container.eventRepository.add(event)
    }

    fun addExpense(expense: com.krata.orbit.data.model.Expense) = viewModelScope.launch {
        container.budgetRepository.addExpense(
            description = expense.description,
            amount = expense.amount,
            categoryId = expense.categoryId,
            date = expense.date
        )
    }

    private fun millisToDate(millis: Long): LocalDate =
        java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
}
