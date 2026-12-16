package com.krata.orbit.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun `parse accepts plain and decorated amounts`() {
        assertEquals(Money(120_000), Money.parse("1200"))
        assertEquals(Money(120_050), Money.parse("1200.50"))
        assertEquals(Money(120_050), Money.parse("1,200.50"))
        assertEquals(Money(120_000), Money.parse("₹1200"))
    }

    @Test
    fun `parse rejects invalid input`() {
        assertNull(Money.parse(""))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("-5"))
        assertNull(Money.parse("12.345"))
    }

    @Test
    fun `arithmetic is exact`() {
        var total = Money.Zero
        repeat(10) { total += Money(10) }
        assertEquals(Money(100), total)
        assertEquals(Money(90), total - Money(10))
        assertTrue(total > Money(99))
    }

    @Test
    fun `formatting omits decimals for whole amounts`() {
        assertEquals("₹1,200", MoneyFormat.format(Money(120_000)))
        assertEquals("₹1,200.50", MoneyFormat.format(Money(120_050)))
        assertEquals("-₹50", MoneyFormat.format(Money(-5_000)))
    }

    @Test
    fun `budget month aggregates spending by category and day`() {
        val food = BudgetCategory(1, "Food", CategoryIcon.FOOD)
        val travel = BudgetCategory(2, "Travel", CategoryIcon.TRANSPORT)
        val month = BudgetMonth(
            amount = Money(100_000),
            categories = listOf(food, travel),
            expenses = listOf(
                Expense(1, "Lunch", Money(20_000), 1, "Food", java.time.LocalDate.of(2026, 3, 1)),
                Expense(2, "Bus", Money(5_000), 2, "Travel", java.time.LocalDate.of(2026, 3, 1)),
                Expense(3, "Dinner", Money(30_000), 1, "Food", java.time.LocalDate.of(2026, 3, 2))
            )
        )

        assertEquals(Money(55_000), month.spent)
        assertEquals(Money(45_000), month.remaining)
        assertEquals(Money(50_000), month.spentIn(1))
        // Ordered by spend, descending: Food then Travel.
        assertEquals(listOf(1L, 2L), month.byCategory().map { it.first.id })
        assertTrue(!month.isOverBudget)
    }

    @Test
    fun `budget month flags overspending`() {
        val month = BudgetMonth(
            amount = Money(10_000),
            categories = emptyList(),
            expenses = listOf(
                Expense(1, "Big", Money(15_000), null, "", java.time.LocalDate.of(2026, 3, 4))
            )
        )
        assertTrue(month.isOverBudget)
        assertEquals(1f, month.progress, 0.001f)
    }

    @Test
    fun `default monthly budget is ten thousand rupees`() {
        assertEquals(Money(1_000_000), BudgetMonth().amount)
        assertEquals(10_000.0, DEFAULT_MONTHLY_BUDGET, 0.0)
    }
}
