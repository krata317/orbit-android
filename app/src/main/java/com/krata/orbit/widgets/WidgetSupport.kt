package com.krata.orbit.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.net.toUri
import com.krata.orbit.MainActivity
import com.krata.orbit.OrbitApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Actions and extras shared by every Orbit widget. */
object WidgetContract {

    const val ACTION_TOGGLE_TASK = "com.krata.orbit.widget.action.TOGGLE_TASK"

    const val EXTRA_TASK_ID = "extra_task_id"

    const val EXTRA_QUICK_ADD_KIND = "extra_quick_add_kind"
    const val KIND_TASK = "task"
    const val KIND_HABIT = "habit"
    const val KIND_EVENT = "event"
    const val KIND_EXPENSE = "expense"

    /** Stable request codes so PendingIntents can be updated rather than duplicated. */
    fun requestCode(vararg parts: Any): Int = parts.joinToString("|").hashCode()
}

/**
 * Base class that gives every provider the same lifecycle: render off the main thread while holding
 * the broadcast open, and refresh after the user changes something on the device.
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    protected abstract suspend fun render(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray
    )

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        widgetScope(context).launch {
            try {
                render(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        internal fun widgetScope(context: Context): CoroutineScope =
            (context.applicationContext as? OrbitApp)?.container?.appScope
                ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

// ── Shared RemoteViews helpers ────────────────────────────────────────────────

internal fun Context.openAppIntent(tab: String? = null): PendingIntent {
    val intent = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        tab?.let { putExtra(com.krata.orbit.notifications.OrbitNotifications.EXTRA_TAB, it) }
    }
    return PendingIntent.getActivity(
        this,
        WidgetContract.requestCode("open_app", tab ?: "home"),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun Context.openNewNoteIntent(): PendingIntent {
    val intent = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(
            com.krata.orbit.notifications.OrbitNotifications.EXTRA_TAB,
            com.krata.orbit.notifications.OrbitNotifications.TAB_NOTES
        )
        putExtra(com.krata.orbit.notifications.OrbitNotifications.EXTRA_OPEN_NOTE_EDITOR, true)
    }
    return PendingIntent.getActivity(
        this,
        WidgetContract.requestCode("open_new_note"),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun Context.quickAddIntent(kind: String): PendingIntent {
    val intent = Intent(this, QuickAddActivity::class.java).apply {
        putExtra(WidgetContract.EXTRA_QUICK_ADD_KIND, kind)
        data = "orbit://widget/quick-add/$kind".toUri()
    }
    return PendingIntent.getActivity(
        this,
        WidgetContract.requestCode("quick_add", kind),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun Context.toggleBroadcast(
    action: String,
    vararg extras: Pair<String, Long>,
    uniqueKey: String
): PendingIntent {
    val intent = Intent(this, WidgetActionReceiver::class.java).apply {
        setAction(action)
        data = "orbit://widget/$action/$uniqueKey".toUri()
        extras.forEach { (key, value) -> putExtra(key, value) }
    }
    return PendingIntent.getBroadcast(
        this,
        WidgetContract.requestCode(action, uniqueKey),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

internal fun RemoteViews.setRows(
    containerId: Int,
    rows: List<RemoteViews>
) {
    removeAllViews(containerId)
    rows.forEach { addView(containerId, it) }
}
