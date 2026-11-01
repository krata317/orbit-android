package com.krata.orbit.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.krata.orbit.data.local.dao.BudgetDao
import com.krata.orbit.data.local.dao.EventDao
import com.krata.orbit.data.local.dao.HabitDao
import com.krata.orbit.data.local.dao.TaskDao
import com.krata.orbit.data.local.entity.BudgetCategoryEntity
import com.krata.orbit.data.local.entity.BudgetMonthEntity
import com.krata.orbit.data.local.entity.EventEntity
import com.krata.orbit.data.local.entity.ExpenseEntity
import com.krata.orbit.data.local.entity.HabitCompletionEntity
import com.krata.orbit.data.local.entity.HabitEntity
import com.krata.orbit.data.local.entity.TaskEntity
import com.krata.orbit.data.model.DEFAULT_CATEGORIES
import java.time.YearMonth

@Database(
    entities = [
        TaskEntity::class,
        EventEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        BudgetMonthEntity::class,
        BudgetCategoryEntity::class,
        ExpenseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OrbitDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
    abstract fun habitDao(): HabitDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        private const val DATABASE_NAME = "orbit.db"

        @Volatile
        private var instance: OrbitDatabase? = null

        fun get(context: Context): OrbitDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(context: Context): OrbitDatabase =
            Room.databaseBuilder(context, OrbitDatabase::class.java, DATABASE_NAME)
                .addCallback(seedCallback)
                // V1 had no shipped release; a destructive upgrade is the safest migration path.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        private val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val monthKey = YearMonth.now().toString()

                db.beginTransaction()
                try {
                    DEFAULT_CATEGORIES.forEachIndexed { index, category ->
                        db.execSQL(
                            "INSERT INTO budget_categories (name, icon, sortOrder) VALUES (?, ?, ?)",
                            arrayOf(category.name, category.icon.name, index)
                        )
                    }
                    db.execSQL(
                        "INSERT INTO budget_months (monthKey, amountMinor) VALUES (?, ?)",
                        arrayOf(monthKey, 2_000_000L)
                    )
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
