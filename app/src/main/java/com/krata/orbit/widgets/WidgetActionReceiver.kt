package com.krata.orbit.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krata.orbit.OrbitApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles taps on interactive widget rows. Every action is validated against the database before it
 * is written, so a stale widget can never create or toggle a record that no longer exists.
 */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? OrbitApp ?: return
        val container = app.container
        val pending = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    WidgetContract.ACTION_TOGGLE_TASK -> {
                        val id = intent.getLongExtra(WidgetContract.EXTRA_TASK_ID, -1L)
                        if (id > 0) container.taskRepository.findTask(id)?.let { task ->
                            container.taskRepository.toggle(task)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
