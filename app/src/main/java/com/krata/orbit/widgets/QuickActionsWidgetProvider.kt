package com.krata.orbit.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.krata.orbit.R
import com.krata.orbit.notifications.OrbitNotifications

/**
 * Quick-actions widget: a single 4x1 strip with one tap target per record type. Each disc opens the
 * matching quick-add dialog, and tapping the strip outside the discs opens Home.
 */
class QuickActionsWidgetProvider : BaseWidgetProvider() {

    override suspend fun render(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        widgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_add).apply {
                setOnClickPendingIntent(
                    R.id.widget_action_task,
                    context.quickAddIntent(WidgetContract.KIND_TASK)
                )
                setOnClickPendingIntent(
                    R.id.widget_action_note,
                    context.openNewNoteIntent()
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
                setOnClickPendingIntent(
                    R.id.widget_root,
                    context.openAppIntent(OrbitNotifications.TAB_HOME)
                )
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        suspend fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickActionsWidgetProvider::class.java))
            if (ids.isEmpty()) return
            QuickActionsWidgetProvider().render(context, manager, ids)
        }
    }
}
