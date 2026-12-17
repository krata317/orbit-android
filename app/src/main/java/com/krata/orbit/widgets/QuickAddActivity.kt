package com.krata.orbit.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.krata.orbit.AppContainer
import com.krata.orbit.OrbitApp
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.ui.sheets.EventSheet
import com.krata.orbit.ui.sheets.ExpenseSheet
import com.krata.orbit.ui.sheets.HabitSheet
import com.krata.orbit.ui.sheets.TaskSheet
import com.krata.orbit.ui.theme.OrbitTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Transparent, dialog-styled activity launched by the widgets. It hosts the app's own add sheets in
 * the fixed widget theme (Graphite & Mint), so entries from the home screen get the same look,
 * validation and behaviour as inside the app.
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OrbitApp).container
        val kind = intent?.getStringExtra(WidgetContract.EXTRA_QUICK_ADD_KIND)
            ?: WidgetContract.KIND_TASK

        setContent {
            OrbitTheme(theme = AppTheme.WIDGET_THEME) {
                QuickAddHost(
                    container = container,
                    kind = kind,
                    onDismiss = { finish() }
                )
            }
        }
    }
}

@Composable
private fun QuickAddHost(
    container: AppContainer,
    kind: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    when (kind) {
        WidgetContract.KIND_HABIT -> HabitSheet(
            existing = null,
            onDismiss = onDismiss,
            onSubmit = { habit ->
                scope.launch {
                    container.habitRepository.add(habit)
                    onDismiss()
                }
            }
        )

        WidgetContract.KIND_EVENT -> EventSheet(
            existing = null,
            onDismiss = onDismiss,
            onSubmit = { event ->
                scope.launch {
                    container.eventRepository.add(event)
                    onDismiss()
                }
            }
        )

        WidgetContract.KIND_EXPENSE -> {
            var categories by remember { mutableStateOf<List<BudgetCategory>?>(null) }
            LaunchedEffect(Unit) {
                categories = container.budgetRepository.observeCategories().first()
            }
            // Wait for the categories so the sheet never flashes its empty-state message.
            categories?.let { list ->
                ExpenseSheet(
                    existing = null,
                    categories = list,
                    onDismiss = onDismiss,
                    onSubmit = { expense ->
                        scope.launch {
                            container.budgetRepository.addExpense(
                                description = expense.description,
                                amount = expense.amount,
                                categoryId = expense.categoryId,
                                date = expense.date
                            )
                            onDismiss()
                        }
                    }
                )
            }
        }

        else -> TaskSheet(
            existing = null,
            onDismiss = onDismiss,
            onSubmit = { task ->
                scope.launch {
                    container.taskRepository.add(
                        title = task.title,
                        notes = task.notes,
                        dueDate = task.dueDate,
                        isUrgent = task.isUrgent
                    )
                    onDismiss()
                }
            }
        )
    }
}
