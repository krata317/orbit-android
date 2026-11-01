package com.krata.orbit.ui.sheets

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.Task
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.forms.EventFormFields
import com.krata.orbit.ui.forms.ExpenseFormFields
import com.krata.orbit.ui.forms.HabitFormFields
import com.krata.orbit.ui.forms.TaskFormFields
import com.krata.orbit.ui.forms.rememberEventFormState
import com.krata.orbit.ui.forms.rememberExpenseFormState
import com.krata.orbit.ui.forms.rememberHabitFormState
import com.krata.orbit.ui.forms.rememberTaskFormState

/**
 * Create/edit sheets shared by the tab screens, the dashboard and the widget quick-add flow so the
 * same validation and field ordering applies everywhere.
 */

@Composable
fun TaskSheet(
    existing: Task?,
    onDismiss: () -> Unit,
    onSubmit: (Task) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val state = rememberTaskFormState(existing)
    OrbitBottomSheet(
        title = if (existing == null) "New task" else "Edit task",
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Add task" else "Save",
        onPrimaryAction = { onSubmit(state.build()) },
        primaryActionEnabled = state.isValid,
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        TaskFormFields(state)
        if (onDelete != null) {
            Spacer(Modifier.height(8.dp))
            OrbitOutlinedButton(
                text = "Delete task",
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Delete,
                destructive = true
            )
        }
    }
}

@Composable
fun EventSheet(
    existing: Event?,
    onDismiss: () -> Unit,
    onSubmit: (Event) -> Unit
) {
    val state = rememberEventFormState(existing)
    OrbitBottomSheet(
        title = if (existing == null) "New event" else "Edit event",
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Add event" else "Save",
        onPrimaryAction = { onSubmit(state.build()) },
        primaryActionEnabled = state.isValid,
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        EventFormFields(state)
    }
}

@Composable
fun HabitSheet(
    existing: Habit?,
    onDismiss: () -> Unit,
    onSubmit: (Habit) -> Unit
) {
    val state = rememberHabitFormState(existing)
    OrbitBottomSheet(
        title = if (existing == null) "New habit" else "Edit habit",
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Add habit" else "Save",
        onPrimaryAction = { onSubmit(state.build()) },
        primaryActionEnabled = state.isValid,
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        HabitFormFields(state)
    }
}

@Composable
fun ExpenseSheet(
    existing: Expense?,
    categories: List<BudgetCategory>,
    onDismiss: () -> Unit,
    onSubmit: (Expense) -> Unit
) {
    val state = rememberExpenseFormState(
        existing = existing,
        defaultCategoryId = categories.firstOrNull()?.id
    )
    OrbitBottomSheet(
        title = if (existing == null) "New expense" else "Edit expense",
        onDismiss = onDismiss,
        primaryActionLabel = if (existing == null) "Add expense" else "Save",
        onPrimaryAction = { onSubmit(state.build()) },
        primaryActionEnabled = state.isValid,
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        if (categories.isEmpty()) {
            androidx.compose.material3.Text(
                text = "Create a category first from Budget → Manage categories.",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            ExpenseFormFields(state, categories)
        }
    }
}
