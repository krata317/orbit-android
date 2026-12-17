package com.krata.orbit.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import com.krata.orbit.OrbitApp
import com.krata.orbit.R
import com.krata.orbit.data.model.Task
import com.krata.orbit.notifications.OrbitNotifications
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Interactive task widget themed with Graphite & Mint. Each row toggles completion straight from the
 * launcher (completed tasks stay visible with a strikethrough), and the whole widget re-renders
 * after every change so multiple instances stay in sync.
 */
class TasksWidgetProvider : BaseWidgetProvider() {

    override suspend fun render(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val container = (context.applicationContext as OrbitApp).container
        val today = LocalDate.now()
        val tasks = container.taskRepository.observeTasks().first()

        val open = tasks.filter { task ->
            !task.isCompleted && (task.dueDate == null || !task.dueDate.isAfter(today))
        }
        val completedToday = tasks.filter { task ->
            task.isCompleted && task.completedAt?.let { millisToDate(it) } == today
        }
        val combined = open + completedToday
        val overdue = open.count { it.isOverdue(today) }
        val visible = combined.take(MAX_ROWS)

        val counter = when {
            combined.isEmpty() -> "No tasks"
            open.isEmpty() -> "All done"
            else -> "${open.size} open"
        }
        val footer = when {
            combined.isEmpty() -> "Nothing left for today"
            overdue > 0 -> "$overdue overdue · tap a task to complete"
            visible.size < combined.size -> "+${combined.size - visible.size} more in Orbit"
            else -> "Tap a task to complete"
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
                    R.id.widget_root,
                    context.openAppIntent(OrbitNotifications.TAB_HOME)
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

    private fun rowFor(context: Context, task: Task, today: LocalDate): RemoteViews {
        val completed = task.isCompleted
        return RemoteViews(context.packageName, R.layout.widget_row_item).apply {
            setImageViewResource(
                R.id.row_check,
                if (completed) R.drawable.ic_widget_checked else R.drawable.ic_widget_unchecked
            )
            setTextViewText(R.id.row_title, task.title)

            if (completed) {
                setInt(
                    R.id.row_title,
                    "setPaintFlags",
                    Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
                )
                setTextColor(R.id.row_title, COMPLETED_TEXT_COLOR)
            } else {
                setInt(R.id.row_title, "setPaintFlags", Paint.ANTI_ALIAS_FLAG)
                setTextColor(R.id.row_title, OPEN_TEXT_COLOR)
            }

            val trailing = when {
                completed -> null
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

            // Tapping the row behaves exactly like tapping its checkbox.
            val toggle = context.toggleBroadcast(
                action = WidgetContract.ACTION_TOGGLE_TASK,
                WidgetContract.EXTRA_TASK_ID to task.id,
                uniqueKey = "task-${task.id}"
            )
            setOnClickPendingIntent(R.id.row_check, toggle)
            setOnClickPendingIntent(R.id.row_root, toggle)
        }
    }

    private fun millisToDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    companion object {
        private const val MAX_ROWS = 3
        private const val OPEN_TEXT_COLOR = 0xFFF5FCFA.toInt()
        private const val COMPLETED_TEXT_COLOR = 0xFFA7ACAA.toInt()

        suspend fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetProvider::class.java))
            if (ids.isEmpty()) return
            TasksWidgetProvider().render(context, manager, ids)
        }
    }
}
