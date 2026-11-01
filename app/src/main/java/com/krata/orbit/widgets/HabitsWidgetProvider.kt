package com.krata.orbit.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.krata.orbit.OrbitApp
import com.krata.orbit.R
import com.krata.orbit.data.model.Habit
import com.krata.orbit.domain.HabitSchedule
import com.krata.orbit.notifications.OrbitNotifications
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Habit widget for the current day. Tapping a row ticks or un-ticks the habit, and the streak shown
 * updates immediately because the repository recomputes it from completion history.
 */
class HabitsWidgetProvider : BaseWidgetProvider() {

    override suspend fun render(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val container = (context.applicationContext as OrbitApp).container
        val today = LocalDate.now()
        val habits = container.habitRepository.observeHabits().first()

        val scheduled = habits.filter { HabitSchedule.isScheduled(it, today) }
        val done = scheduled.count { it.isCompletedOn(today) }
        val visible = scheduled.take(MAX_ROWS)

        val counter = when {
            scheduled.isEmpty() -> "Nothing today"
            done == scheduled.size -> "All done"
            else -> "$done/${scheduled.size} done"
        }
        val footer = when {
            scheduled.isEmpty() -> "No habits scheduled today"
            visible.size < scheduled.size -> "+${scheduled.size - visible.size} more in Orbit"
            else -> "Tap a circle to log a habit"
        }

        widgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_list).apply {
                setTextViewText(R.id.widget_title, "Habits")
                setTextViewText(R.id.widget_counter, counter)
                setTextViewText(R.id.widget_footer, footer)
                setOnClickPendingIntent(
                    R.id.widget_action_add,
                    context.quickAddIntent(WidgetContract.KIND_HABIT)
                )
                setOnClickPendingIntent(
                    R.id.widget_title,
                    context.openAppIntent(OrbitNotifications.TAB_HABITS)
                )

                if (visible.isEmpty()) {
                    setViewVisibility(R.id.widget_rows, View.GONE)
                    setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    setTextViewText(R.id.widget_empty, "No habits scheduled today.")
                    setRows(R.id.widget_rows, emptyList())
                } else {
                    setViewVisibility(R.id.widget_rows, View.VISIBLE)
                    setViewVisibility(R.id.widget_empty, View.GONE)
                    setRows(R.id.widget_rows, visible.map { habit -> rowFor(context, habit, today) })
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun rowFor(context: Context, habit: Habit, today: LocalDate): RemoteViews {
        val completed = habit.isCompletedOn(today)
        val streak = HabitSchedule.currentStreak(habit, today)
        return RemoteViews(context.packageName, R.layout.widget_row_item).apply {
            setImageViewResource(
                R.id.row_check,
                if (completed) R.drawable.ic_widget_checked else R.drawable.ic_widget_unchecked
            )
            setTextViewText(R.id.row_title, habit.name)
            if (streak > 0) {
                setViewVisibility(R.id.row_trailing, View.VISIBLE)
                setTextViewText(R.id.row_trailing, "$streak")
            } else {
                setViewVisibility(R.id.row_trailing, View.GONE)
            }
            setOnClickPendingIntent(
                R.id.row_check,
                context.toggleBroadcast(
                    action = WidgetContract.ACTION_TOGGLE_HABIT,
                    WidgetContract.EXTRA_HABIT_ID to habit.id,
                    WidgetContract.EXTRA_EPOCH_DAY to today.toEpochDay(),
                    uniqueKey = "habit-${habit.id}-${today.toEpochDay()}"
                )
            )
            setOnClickPendingIntent(
                R.id.row_root,
                context.openAppIntent(OrbitNotifications.TAB_HABITS)
            )
        }
    }

    companion object {
        private const val MAX_ROWS = 4

        suspend fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HabitsWidgetProvider::class.java))
            if (ids.isEmpty()) return
            HabitsWidgetProvider().render(context, manager, ids)
        }
    }
}
