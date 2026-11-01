package com.krata.orbit.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.krata.orbit.OrbitApp
import com.krata.orbit.R
import com.krata.orbit.data.model.Task
import com.krata.orbit.notifications.OrbitNotifications
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Interactive task widget. Each row toggles completion straight from the launcher — no need to open
 * the app — and the whole widget re-renders after every change so multiple instances stay in sync.
 */
class TasksWidgetProvider : BaseWidgetProvider() {

    override suspend fun render(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val container = (context.applicationContext as OrbitApp).container
        val today = LocalDate.now()
        val tasks = container.taskRepository.observeTasks().first()

        val open = tasks.filter { !it.isCompleted }
        val overdue = open.count { it.isOverdue(today) }
        val visible = open.take(MAX_ROWS)

        val counter = when {
            open.isEmpty() -> "All done"
            else -> "${open.size} open"
        }
        val footer = when {
            open.isEmpty() -> "Nothing left for today"
            overdue > 0 -> "$overdue overdue · tap a circle to complete"
            visible.size < open.size -> "+${open.size - visible.size} more in Orbit"
            else -> "Tap a circle to complete"
        }

        widgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_list).apply {
                setTextViewText(R.id.widget_title, "Today")
                setTextViewText(R.id.widget_counter, counter)
                setTextViewText(R.id.widget_footer, footer)
                setOnClickPendingIntent(
                    R.id.widget_action_add,
                    context.quickAddIntent(WidgetContract.KIND_TASK)
                )
                setOnClickPendingIntent(
                    R.id.widget_title,
                    context.openAppIntent(OrbitNotifications.TAB_HOME)
                )

                if (visible.isEmpty()) {
                    setViewVisibility(R.id.widget_rows, View.GONE)
                    setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    setTextViewText(R.id.widget_empty, "Nothing left for today. Tap + to add a task.")
                    setRows(R.id.widget_rows, emptyList())
                } else {
                    setViewVisibility(R.id.widget_rows, View.VISIBLE)
                    setViewVisibility(R.id.widget_empty, View.GONE)
                    setRows(R.id.widget_rows, visible.map { task -> rowFor(context, task, today) })
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun rowFor(context: Context, task: Task, today: LocalDate): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_row_item).apply {
            setImageViewResource(R.id.row_check, R.drawable.ic_widget_unchecked)
            setTextViewText(R.id.row_title, task.title)

            val trailing = when {
                task.isOverdue(today) -> "Overdue"
                task.isUrgent -> "Urgent"
                else -> null
            }
            if (trailing == null) {
                setViewVisibility(R.id.row_trailing, View.GONE)
            } else {
                setViewVisibility(R.id.row_trailing, View.VISIBLE)
                setTextViewText(R.id.row_trailing, trailing)
            }

            setOnClickPendingIntent(
                R.id.row_check,
                context.toggleBroadcast(
                    action = WidgetContract.ACTION_TOGGLE_TASK,
                    WidgetContract.EXTRA_TASK_ID to task.id,
                    uniqueKey = "task-${task.id}"
                )
            )
            setOnClickPendingIntent(R.id.row_root, context.openAppIntent(OrbitNotifications.TAB_HOME))
        }

    companion object {
        private const val MAX_ROWS = 4

        suspend fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetProvider::class.java))
            if (ids.isEmpty()) return
            TasksWidgetProvider().render(context, manager, ids)
        }
    }
}
