package com.krata.orbit.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.MilestoneCelebration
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

data class HabitRowState(
    val habit: Habit,
    val streak: Int,
    val bestStreak: Int,
    val completedToday: Boolean,
    val scheduledToday: Boolean,
    val week: List<LocalDate>,
    val consistency: Float
)

data class HabitsUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val habits: List<HabitRowState> = emptyList()
) {
    val scheduledToday: Int get() = habits.count { it.scheduledToday }
    val doneToday: Int get() = habits.count { it.scheduledToday && it.completedToday }
    val todayProgress: Float
        get() = if (scheduledToday == 0) 0f else doneToday.toFloat() / scheduledToday
}

class HabitsViewModel(private val container: AppContainer) : ViewModel() {

    /** One-shot milestone events. A shared flow (not state) so a celebration cannot replay. */
    private val _celebrations = MutableSharedFlow<MilestoneCelebration>(extraBufferCapacity = 1)
    val celebrations: SharedFlow<MilestoneCelebration> = _celebrations.asSharedFlow()

    val uiState: StateFlow<HabitsUiState> = combine(
        container.habitRepository.observeHabits(),
        todayFlow()
    ) { habits, today ->
        val rows = habits.map { habit ->
            val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
            HabitRowState(
                habit = habit,
                streak = HabitSchedule.currentStreak(habit, today),
                bestStreak = maxOf(habit.bestStreak, HabitSchedule.currentStreak(habit, today)),
                completedToday = habit.isCompletedOn(today),
                scheduledToday = HabitSchedule.isScheduled(habit, today),
                week = week,
                consistency = HabitSchedule.consistency(habit, today)
            )
        }.sortedWith(
            compareByDescending<HabitRowState> { it.scheduledToday }
                .thenBy { it.completedToday }
                .thenBy { it.habit.name.lowercase() }
        )
        HabitsUiState(isLoading = false, today = today, habits = rows)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState()
    )

    fun add(habit: Habit) = viewModelScope.launch {
        container.habitRepository.add(habit)
    }

    fun update(habit: Habit) = viewModelScope.launch {
        container.habitRepository.update(habit)
    }

    fun toggle(habit: Habit, date: LocalDate) = viewModelScope.launch {
        container.habitRepository.toggle(habit, date)?.let { celebration ->
            _celebrations.emit(celebration)
        }
    }

    fun delete(habit: Habit) = viewModelScope.launch {
        container.habitRepository.delete(habit)
    }

    fun deleteHabits(ids: Collection<Long>, onResult: (Int) -> Unit = {}) = viewModelScope.launch {
        onResult(container.habitRepository.deleteMany(ids))
    }
}
