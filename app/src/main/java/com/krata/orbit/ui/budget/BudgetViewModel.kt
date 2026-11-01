package com.krata.orbit.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.BudgetMonth
import com.krata.orbit.data.model.CategoryIcon
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Money
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class BudgetUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val budget: BudgetMonth = BudgetMonth()
) {
    val isCurrentMonth: Boolean get() = month == YearMonth.now()
    val categories: List<BudgetCategory> get() = budget.categories
    val expenses: List<Expense> get() = budget.expenses
    val spent: Money get() = budget.spent
    val remaining: Money get() = budget.remaining
    val overBudget: Boolean get() = budget.isOverBudget
    val categoryBreakdown: List<Pair<BudgetCategory, Money>> get() = budget.byCategory()
}

class BudgetViewModel(private val container: AppContainer) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<BudgetUiState> = month
        .flatMapLatest { selected ->
            container.budgetRepository.observeMonth(selected).map { budget ->
                BudgetUiState(isLoading = false, month = selected, budget = budget)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetUiState()
        )

    init {
        viewModelScope.launch { container.budgetRepository.ensureDefaults() }
    }

    fun showPreviousMonth() {
        month.value = month.value.minusMonths(1)
    }

    fun showNextMonth() {
        month.value = month.value.plusMonths(1)
    }

    fun jumpToCurrentMonth() {
        month.value = YearMonth.now()
    }

    fun addExpense(expense: Expense) = viewModelScope.launch {
        container.budgetRepository.addExpense(
            description = expense.description,
            amount = expense.amount,
            categoryId = expense.categoryId,
            date = expense.date
        )
    }

    fun updateExpense(expense: Expense) = viewModelScope.launch {
        container.budgetRepository.updateExpense(expense)
    }

    fun deleteExpense(expense: Expense) = viewModelScope.launch {
        container.budgetRepository.deleteExpense(expense)
    }

    fun setBudget(amount: Money) = viewModelScope.launch {
        container.budgetRepository.setBudget(uiState.value.month, amount)
    }

    fun addCategory(name: String) = viewModelScope.launch {
        container.budgetRepository.addCategory(name, CategoryIcon.OTHER)
    }

    fun deleteCategory(category: BudgetCategory) = viewModelScope.launch {
        container.budgetRepository.deleteCategory(category)
    }
}
