package com.krata.orbit.data.model

import java.time.LocalDate
import java.time.LocalDateTime

// ─────────────────────────────────────────────────────────────────────────────
// Tasks
// ─────────────────────────────────────────────────────────────────────────────

/**
 * A single actionable item. A task without a [dueDate] belongs to the "today" list, which is
 * the default and matches how most people use a daily task list.
 */
data class Task(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isUrgent: Boolean = false,
    val dueDate: LocalDate? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
) {
    /** True when the task is still open and its due date is in the past. */
    fun isOverdue(today: LocalDate): Boolean =
        !isCompleted && dueDate != null && dueDate.isBefore(today)
}

// ─────────────────────────────────────────────────────────────────────────────
// Events
// ─────────────────────────────────────────────────────────────────────────────

enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }

/**
 * A calendar entry. [occurrence] always holds the *next pending* occurrence of the series so the
 * UI never has to resolve recurrence itself.
 */
data class Event(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val occurrence: LocalDateTime,
    val durationMinutes: Int = DEFAULT_EVENT_DURATION_MINUTES,
    val recurrence: Recurrence = Recurrence.NONE,
    val weekday: Int = -1,
    val monthDays: List<Int> = emptyList(),
    val isCompleted: Boolean = false,
    val seriesStart: LocalDateTime = occurrence,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isRecurring: Boolean get() = recurrence != Recurrence.NONE
}

const val DEFAULT_EVENT_DURATION_MINUTES = 60

// ─────────────────────────────────────────────────────────────────────────────
// Habits
// ─────────────────────────────────────────────────────────────────────────────

enum class HabitFrequency { DAILY, WEEKLY, MONTHLY }

data class Habit(
    val id: Long = 0L,
    val name: String,
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val weekday: Int = -1,
    val monthDays: List<Int> = emptyList(),
    val createdAt: LocalDate = LocalDate.now(),
    val bestStreak: Int = 0,
    /** Completion dates inside the loaded window, used for streak and consistency maths. */
    val completedDates: Set<LocalDate> = emptySet()
) {
    fun isCompletedOn(date: LocalDate): Boolean = date in completedDates
}

/**
 * A milestone unlocked by a habit. [achievedOn] is the date the streak first reached [days]; the
 * value is persisted so celebrations never repeat and the achievement date stays stable even if
 * later edits shorten the streak.
 */
data class HabitMilestone(
    val days: Int,
    val achievedOn: LocalDate?
) {
    val isAchieved: Boolean get() = achievedOn != null
}

/** Emitted once, at the moment a streak crosses a milestone, so the UI can celebrate it. */
data class MilestoneCelebration(
    val habitId: Long,
    val habitName: String,
    val days: Int
)

/**
 * Streak thresholds that unlock an achievement. Values are day counts and must stay unique: the
 * achievement table is keyed by (habit, days).
 */
val HABIT_MILESTONES = listOf(1, 3, 5, 7, 10, 21, 30, 50, 75, 100, 200, 365)

// ─────────────────────────────────────────────────────────────────────────────
// Budget
// ─────────────────────────────────────────────────────────────────────────────

enum class CategoryIcon {
    FOOD, SHOPPING, CART, BILLS, ENTERTAINMENT, TRANSPORT, HEALTH, EDUCATION, OTHER
}

data class BudgetCategory(
    val id: Long = 0L,
    val name: String,
    val icon: CategoryIcon = CategoryIcon.OTHER,
    val sortOrder: Int = 0
)

data class Expense(
    val id: Long = 0L,
    val description: String,
    val amount: Money,
    val categoryId: Long?,
    val categoryName: String,
    val date: LocalDate,
    val createdAt: Long = System.currentTimeMillis()
)

data class BudgetMonth(
    val amount: Money = Money.ofMajor(DEFAULT_MONTHLY_BUDGET),
    val categories: List<BudgetCategory> = emptyList(),
    val expenses: List<Expense> = emptyList()
) {
    val spent: Money get() = expenses.fold(Money.Zero) { acc, e -> acc + e.amount }
    val remaining: Money get() = amount - spent
    val progress: Float
        get() = if (amount.minor <= 0L) 0f
        else (spent.major / amount.major).toFloat().coerceIn(0f, 1f)
    val isOverBudget: Boolean get() = spent > amount

    fun spentIn(categoryId: Long): Money =
        expenses.filter { it.categoryId == categoryId }.fold(Money.Zero) { acc, e -> acc + e.amount }

    /** Category totals ordered by spend, descending. */
    fun byCategory(): List<Pair<BudgetCategory, Money>> =
        categories.map { c -> c to spentIn(c.id) }
            .filter { it.second.minor > 0L }
            .sortedByDescending { it.second.minor }
}

const val DEFAULT_MONTHLY_BUDGET = 10_000.0

val DEFAULT_CATEGORIES = listOf(
    BudgetCategory(0, "Food & Drinks", CategoryIcon.FOOD),
    BudgetCategory(0, "Groceries", CategoryIcon.SHOPPING),
    BudgetCategory(0, "Shopping", CategoryIcon.CART),
    BudgetCategory(0, "Transport", CategoryIcon.TRANSPORT),
    BudgetCategory(0, "Bills & Utilities", CategoryIcon.BILLS),
    BudgetCategory(0, "Entertainment", CategoryIcon.ENTERTAINMENT),
    BudgetCategory(0, "Health", CategoryIcon.HEALTH),
    BudgetCategory(0, "Education", CategoryIcon.EDUCATION),
    BudgetCategory(0, "Other", CategoryIcon.OTHER)
)

// ─────────────────────────────────────────────────────────────────────────────
// Shared
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Orbit's ten colour themes: five light themes built on white and light-gray backgrounds and five
 * dark themes built on black and dark-gray backgrounds. Each theme pairs its background with one
 * accent colour; the exact colours live in the theme layer.
 */
enum class AppTheme(val displayName: String, val isDark: Boolean) {
    // Light themes
    SNOW_COBALT("Snow & Cobalt", false),
    IVORY_TERRACOTTA("Ivory & Terracotta", false),
    MIST_EUCALYPTUS("Mist & Eucalyptus", false),
    LINEN_PLUM("Linen & Plum", false),
    STONE_SAFFRON("Stone & Saffron", false),

    // Dark themes
    MIDNIGHT_AZURE("Midnight & Azure", true),
    CHARCOAL_AMBER("Charcoal & Amber", true),
    GRAPHITE_MINT("Graphite & Mint", true),
    ONYX_CORAL("Onyx & Coral", true),
    SLATE_ORCHID("Slate & Orchid", true);

    companion object {
        /** The theme Orbit opens with. */
        val DEFAULT = MIDNIGHT_AZURE

        /** The fixed app theme used by the home screen widgets and their add sheets. */
        val WIDGET_THEME = GRAPHITE_MINT

        /** Maps a stored preference to a theme; old or unknown values fall back to [DEFAULT]. */
        fun fromStored(name: String?): AppTheme = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

data class ReminderSettings(
    val taskRemindersEnabled: Boolean = false,
    val taskReminderHour: Int = 8,
    val taskReminderMinute: Int = 0,
    val eventRemindersEnabled: Boolean = true,
    val eventLeadMinutes: Int = 30
)

// ─────────────────────────────────────────────────────────────────────────────
// Notes
// ─────────────────────────────────────────────────────────────────────────────

/** A text-only note. [body] uses Orbit's rich-text format; [deletedAt] moves it to the recycle bin. */
data class Note(
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
) {
    val isDeleted: Boolean get() = deletedAt != null
}
