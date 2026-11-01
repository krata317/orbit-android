package com.krata.orbit.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.krata.orbit.R
import com.krata.orbit.OrbitApp
import com.krata.orbit.data.model.MoneyFormat
import com.krata.orbit.domain.HabitSchedule
import com.krata.orbit.notifications.OrbitNotifications
import com.krata.orbit.util.formatShortDate
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

/**
 * Unified quick-add widget: one compact surface with an entry point for each of Orbit's four
 * record types, plus a glanceable summary of the current day.
 */
class QuickAddWidgetProvider : BaseWidgetProvider() {

    override suspend fun render(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val container = (context.applicationContext as OrbitApp).container
        val today = LocalDate.now()

        val tasks = container.taskRepository.observeTasks().first()
        val openTasks = tasks.count { !it.isCompleted }
        val habits = container.habitRepository.observeHabits().first()
        val habitsLeft = habits.count { HabitSchedule.isScheduled(it, today) && !it.isCompletedOn(today) }
        val month = YearMonth.from(today)
        val spent = container.budgetRepository.spentInMonth(month)
        val budget = container.budgetRepository.budgetFor(month)

        val summary = buildString {
            append(if (openTasks == 0) "All tasks clear" else "$openTasks task${if (openTasks == 1) "" else "s"} left")
            append(" · ")
            append(if (habitsLeft == 0) "habits done" else "$habitsLeft habit${if (habitsLeft == 1) "" else "s"} left")
            append(" · ")
            append("${MoneyFormat.format(spent)} of ${MoneyFormat.format(budget)}")
        }

        widgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_add).apply {
                setTextViewText(R.id.widget_date, today.formatShortDate())
                setTextViewText(R.id.widget_summary, summary)

                setOnClickPendingIntent(
                    R.id.widget_action_task,
                    context.quickAddIntent(WidgetContract.KIND_TASK)
                )
                setOnClickPendingIntent(
                    R.id.widget_action_habit,
                    context.quickAddIntent(WidgetContract.KIND_HABIT)
                )
                setOnClickPendingIntent(
                    R.id.widget_action_event,
                    context.quickAddIntent(WidgetContract.KIND_EVENT)
                )
                setOnClickPendingIntent(
                    R.id.widget_action_expense,
                    context.quickAddIntent(WidgetContract.KIND_EXPENSE)
                )
                setOnClickPendingIntent(R.id.widget_title, context.openAppIntent(OrbitNotifications.TAB_HOME))
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        suspend fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickAddWidgetProvider::class.java))
            if (ids.isEmpty()) return
            QuickAddWidgetProvider().render(context, manager, ids)
        }
    }
}
