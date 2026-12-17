package com.krata.orbit.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.krata.orbit.data.local.dao.BudgetDao
import com.krata.orbit.data.local.dao.EventDao
import com.krata.orbit.data.local.dao.HabitDao
import com.krata.orbit.data.local.dao.NoteDao
import com.krata.orbit.data.local.dao.TaskDao
import com.krata.orbit.data.local.entity.BudgetCategoryEntity
import com.krata.orbit.data.local.entity.BudgetMonthEntity
import com.krata.orbit.data.local.entity.EventEntity
import com.krata.orbit.data.local.entity.ExpenseEntity
import com.krata.orbit.data.local.entity.HabitCompletionEntity
import com.krata.orbit.data.local.entity.HabitEntity
import com.krata.orbit.data.local.entity.HabitMilestoneEntity
import com.krata.orbit.data.local.entity.NoteEntity
import com.krata.orbit.data.local.entity.TaskEntity
import com.krata.orbit.data.model.DEFAULT_CATEGORIES
import com.krata.orbit.data.model.DEFAULT_MONTHLY_BUDGET
import com.krata.orbit.data.model.Money
import java.time.YearMonth

@Database(
    entities = [
        TaskEntity::class,
        EventEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        HabitMilestoneEntity::class,
        BudgetMonthEntity::class,
        BudgetCategoryEntity::class,
        ExpenseEntity::class,
        NoteEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class OrbitDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
    abstract fun habitDao(): HabitDao
    abstract fun budgetDao(): BudgetDao
    abstract fun noteDao(): NoteDao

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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                // Safety net for any schema change that has no explicit migration yet.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        /**
         * Adds the milestone table. Rows are back-filled lazily by the habit repository the first
         * time a habit's milestones are read, so existing streaks get their real achievement dates
         * without a heavy migration.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_milestones` (
                        `habitId` INTEGER NOT NULL,
                        `days` INTEGER NOT NULL,
                        `achievedOnEpochDay` INTEGER NOT NULL,
                        PRIMARY KEY(`habitId`, `days`),
                        FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Retires the 69-day milestone. Any row recorded for it on older installs is removed so
         * stored history matches the current milestone list.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM habit_milestones WHERE days = 69")
            }
        }

        /** Adds the notes table, including its recycle-bin column. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `deletedAt` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_deletedAt` ON `notes` (`deletedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")
            }
        }

        private val seedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val monthKey = YearMonth.now().toString()
                val defaultBudgetMinor = Money.ofMajor(DEFAULT_MONTHLY_BUDGET).minor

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
                        arrayOf(monthKey, defaultBudgetMinor)
                    )
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
