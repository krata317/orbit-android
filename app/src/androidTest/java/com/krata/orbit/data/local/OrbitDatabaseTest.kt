package com.krata.orbit.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.krata.orbit.data.repository.BudgetRepository
import com.krata.orbit.data.repository.TaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

/**
 * Exercises the real Room stack on a device: schema creation, seeding, flow propagation and the
 * repository invariants that the UI depends on. Runs on an in-memory database so it never touches
 * the user's data.
 */
@RunWith(AndroidJUnit4::class)
class OrbitDatabaseTest {

    private lateinit var database: OrbitDatabase
    private lateinit var tasks: TaskRepository
    private lateinit var budget: BudgetRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, OrbitDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tasks = TaskRepository(database.taskDao())
        budget = BudgetRepository(database.budgetDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun databaseOpensAndServesQueries() = runBlocking {
        assertNotNull(database.taskDao())
        assertTrue(tasks.observeTasks().first().isEmpty())
    }

    @Test
    fun tasksRoundTripThroughTheRepository() = runBlocking {
        val id = tasks.add(title = "Buy milk", dueDate = LocalDate.now())
        assertTrue(id > 0L)

        val stored = tasks.findTask(id)
        assertNotNull(stored)
        assertEquals("Buy milk", stored!!.title)

        tasks.setCompleted(id, true)
        assertTrue(tasks.findTask(id)!!.isCompleted)

        tasks.delete(tasks.findTask(id)!!)
        assertTrue(tasks.observeTasks().first().isEmpty())
    }

    @Test
    fun blankTitlesAreRejected() = runBlocking {
        val failed = runCatching { tasks.add(title = "   ") }.isFailure
        assertTrue(failed)
    }

    @Test
    fun defaultCategoriesAndBudgetAreSeeded() = runBlocking {
        budget.ensureDefaults()
        val categories = budget.observeCategories().first()
        assertTrue(categories.size >= 8)

        val month = YearMonth.now()
        val budgetAmount = budget.budgetFor(month)
        assertTrue(budgetAmount.minor > 0L)
    }

    @Test
    fun expensesAggregateIntoTheMonth() = runBlocking {
        budget.ensureDefaults()
        val category = budget.observeCategories().first().first()
        val today = LocalDate.now()

        budget.addExpense("Coffee", com.krata.orbit.data.model.Money(25_000), category.id, today)
        budget.addExpense("Lunch", com.krata.orbit.data.model.Money(40_000), category.id, today)

        assertEquals(com.krata.orbit.data.model.Money(65_000), budget.spentInMonth(YearMonth.from(today)))
    }
}
