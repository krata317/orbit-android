package com.krata.orbit.widgets

import android.content.Context
import com.krata.orbit.OrbitApp

/**
 * Entry point for refreshing every placed widget. Requests are funnelled through the app container so
 * bursts of database writes collapse into a single render pass.
 */
object WidgetUpdater {

    fun refreshAll(context: Context) {
        (context.applicationContext as? OrbitApp)?.container?.requestWidgetRefresh()
    }

    /** Renders all widget families immediately. Called by the container on a debounced schedule. */
    suspend fun renderAll(context: Context) {
        QuickAddWidgetProvider.renderAll(context)
        TasksWidgetProvider.renderAll(context)
        HabitsWidgetProvider.renderAll(context)
    }
}
