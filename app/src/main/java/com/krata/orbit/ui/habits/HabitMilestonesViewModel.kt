package com.krata.orbit.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.HABIT_MILESTONES
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.HabitMilestone
import com.krata.orbit.domain.HabitSchedule
import com.krata.orbit.util.todayFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** One row on the milestone page: an achievement, the next target, or a future target. */
data class MilestoneItem(
    val days: Int,
    val achievedOn: LocalDate?,
    /** 0..1 towards [days]; 1 when achieved. */
    val progress: Float,
    val isNext: Boolean
)

data class HabitMilestonesUiState(
    val isLoading: Boolean = true,
    val habitName: String = "",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val items: List<MilestoneItem> = emptyList()
) {
    val achievedCount: Int get() = items.count { it.achievedOn != null }
}

class HabitMilestonesViewModel(
    container: AppContainer,
    habitId: Long
) : ViewModel() {

    val uiState: StateFlow<HabitMilestonesUiState> = combine(
        container.habitRepository.observeHabits().map { habits -> habits.firstOrNull { it.id == habitId } },
        container.habitRepository.observeMilestones(habitId),
        todayFlow()
    ) { habit, milestones, today ->
        if (habit == null) {
            HabitMilestonesUiState(isLoading = false)
        } else {
            buildState(habit, milestones, today)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitMilestonesUiState()
    )

    private fun buildState(
        habit: Habit,
        milestones: List<HabitMilestone>,
        today: LocalDate
    ): HabitMilestonesUiState {
        val current = HabitSchedule.currentStreak(habit, today)
        val best = maxOf(habit.bestStreak, HabitSchedule.currentStreak(habit, today))
        val achieved = milestones.associate { it.days to it.achievedOn }

        var nextAssigned = false
        val items = HABIT_MILESTONES.map { days ->
            val achievedOn = achieved[days]
            val isNext = achievedOn == null && !nextAssigned
            if (isNext) nextAssigned = true
            MilestoneItem(
                days = days,
                achievedOn = achievedOn,
                progress = when {
                    achievedOn != null -> 1f
                    else -> (current.toFloat() / days.toFloat()).coerceIn(0f, 1f)
                },
                isNext = isNext
            )
        }

        return HabitMilestonesUiState(
            isLoading = false,
            habitName = habit.name,
            currentStreak = current,
            bestStreak = best,
            items = items
        )
    }
}
