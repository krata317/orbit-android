package com.krata.orbit.data.repository

import com.krata.orbit.data.local.dao.BudgetDao
import com.krata.orbit.data.local.entity.BudgetMonthEntity
import com.krata.orbit.data.local.toEntity
import com.krata.orbit.data.local.toModel
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.BudgetMonth
import com.krata.orbit.data.model.CategoryIcon
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Money
import com.krata.orbit.data.model.DEFAULT_MONTHLY_BUDGET
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

class BudgetRepository(
    private val dao: BudgetDao,
    private val notifier: DataChangeNotifier = DataChangeNotifier.NoOp
) {

    fun observeCategories(): Flow<List<BudgetCategory>> =
        dao.observeCategories().map { list -> list.map { it.toModel() } }

    /** Budget, categories and expenses for [month], ready for direct rendering. */
    fun observeMonth(month: YearMonth): Flow<BudgetMonth> {
        val from = month.atDay(1).toEpochDay()
        val to = month.atEndOfMonth().toEpochDay()
        return combine(
            dao.observeMonth(month.toString()),
            dao.observeCategories(),
            dao.observeExpensesBetween(from, to)
        ) { monthEntity, categoryEntities, expenseEntities ->
            val categories = categoryEntities.map { it.toModel() }
            val nameById = categories.associate { it.id to it.name }
            val expenses = expenseEntities.map { entity ->
                entity.toModel(nameById[entity.categoryId] ?: "Uncategorised")
            }
            BudgetMonth(
                amount = monthEntity?.let { Money(it.amountMinor) }
                    ?: Money.ofMajor(DEFAULT_MONTHLY_BUDGET),
                categories = categories,
                expenses = expenses
            )
        }
    }

    suspend fun setBudget(month: YearMonth, amount: Money) {
        dao.upsertMonth(BudgetMonthEntity(month.toString(), amount.minor))
        notifier.onDataChanged()
    }

    suspend fun addExpense(
        description: String,
        amount: Money,
        categoryId: Long?,
        date: LocalDate
    ): Long {
        require(description.isNotBlank()) { "Expense description must not be blank" }
        require(amount.minor > 0) { "Expense amount must be positive" }
        val id = dao.insertExpense(
            Expense(
                description = description.trim(),
                amount = amount,
                categoryId = categoryId,
                categoryName = "",
                date = date
            ).toEntity()
        )
        notifier.onDataChanged()
        return id
    }

    suspend fun updateExpense(expense: Expense) {
        require(expense.description.isNotBlank()) { "Expense description must not be blank" }
        require(expense.amount.minor > 0) { "Expense amount must be positive" }
        dao.updateExpense(expense.toEntity())
        notifier.onDataChanged()
    }

    suspend fun deleteExpense(expense: Expense) {
        dao.deleteExpense(expense.toEntity())
        notifier.onDataChanged()
    }

    suspend fun spentInMonth(month: YearMonth): Money {
        val from = month.atDay(1).toEpochDay()
        val to = month.atEndOfMonth().toEpochDay()
        return Money(dao.sumBetween(from, to))
    }

    suspend fun budgetFor(month: YearMonth): Money {
        val entity = dao.findMonth(month.toString())
        return entity?.let { Money(it.amountMinor) } ?: Money.ofMajor(DEFAULT_MONTHLY_BUDGET)
    }

    suspend fun addCategory(name: String, icon: CategoryIcon): Long {
        require(name.isNotBlank()) { "Category name must not be blank" }
        val id = dao.insertCategory(
            BudgetCategory(
                name = name.trim(),
                icon = icon,
                sortOrder = dao.nextCategorySortOrder()
            ).toEntity()
        )
        notifier.onDataChanged()
        return id
    }

    suspend fun deleteCategory(category: BudgetCategory) {
        dao.deleteCategory(category.id)
        notifier.onDataChanged()
    }

    /** Ensures the category list and the current month's budget row exist. Idempotent. */
    suspend fun ensureDefaults() {
        if (dao.categoryCount() == 0) {
            dao.insertCategories(
                com.krata.orbit.data.model.DEFAULT_CATEGORIES.mapIndexed { index, category ->
                    category.copy(sortOrder = index).toEntity()
                }
            )
        }
        val month = YearMonth.now()
        if (dao.findMonth(month.toString()) == null) {
            dao.upsertMonth(
                BudgetMonthEntity(
                    monthKey = month.toString(),
                    amountMinor = Money.ofMajor(DEFAULT_MONTHLY_BUDGET).minor
                )
            )
        }
        notifier.onDataChanged()
    }
}
