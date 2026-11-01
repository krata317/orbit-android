package com.krata.orbit.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.krata.orbit.AppContainer
import com.krata.orbit.OrbitApp
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.Task
import com.krata.orbit.ui.components.OrbitButton
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.forms.EventFormFields
import com.krata.orbit.ui.forms.ExpenseFormFields
import com.krata.orbit.ui.forms.HabitFormFields
import com.krata.orbit.ui.forms.TaskFormFields
import com.krata.orbit.ui.forms.rememberEventFormState
import com.krata.orbit.ui.forms.rememberExpenseFormState
import com.krata.orbit.ui.forms.rememberHabitFormState
import com.krata.orbit.ui.forms.rememberTaskFormState
import com.krata.orbit.ui.theme.OrbitTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Transparent, dialog-styled activity launched by the widgets. It hosts the same form components the
 * in-app sheets use, so widget entries get identical validation and land in the same database.
 *
 * The window is always rendered in Orbit's default dark + blue appearance so it matches the widget
 * that launched it, rather than inheriting whatever theme the app itself is set to.
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OrbitApp).container
        val kind = intent?.getStringExtra(WidgetContract.EXTRA_QUICK_ADD_KIND)
            ?: WidgetContract.KIND_TASK

        setContent {
            OrbitTheme(appTheme = AppTheme.DARK, accent = AccentColor.BLUE) {
                QuickAddHost(
                    container = container,
                    kind = kind,
                    onDismiss = { finish() },
                    onSaved = { finish() }
                )
            }
        }
    }
}

@Composable
private fun QuickAddHost(
    container: AppContainer,
    kind: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var categories by remember { mutableStateOf<List<BudgetCategory>>(emptyList()) }

    LaunchedEffect(Unit) {
        categories = container.budgetRepository.observeCategories().first()
    }

    // No entrance animation: the dialog appears immediately, so the launcher behind it never
    // performs a visible transition.
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val dialogMaxHeight = this.maxHeight * 0.86f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .heightIn(max = dialogMaxHeight)
                .clip(RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                when (kind) {
                    WidgetContract.KIND_HABIT -> HabitQuickAdd(container, onSaved, onDismiss)
                    WidgetContract.KIND_EVENT -> EventQuickAdd(container, onSaved, onDismiss)
                    WidgetContract.KIND_EXPENSE -> ExpenseQuickAdd(container, categories, onSaved, onDismiss)
                    else -> TaskQuickAdd(container, onSaved, onDismiss)
                }
            }
        }
    }
}

@Composable
private fun DialogTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(20.dp))
}

/** Groups a form's fields with generous, consistent breathing room. */
@Composable
private fun FormBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

@Composable
private fun SheetActions(
    confirmLabel: String,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Spacer(Modifier.height(18.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OrbitOutlinedButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
        OrbitButton(
            text = confirmLabel,
            onClick = onConfirm,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TaskQuickAdd(container: AppContainer, onSaved: () -> Unit, onDismiss: () -> Unit) {
    val state = rememberTaskFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New task")
    FormBody { TaskFormFields(state) }
    SheetActions(
        confirmLabel = "Add task",
        enabled = state.isValid,
        onConfirm = {
            val task: Task = state.build()
            scope.launch {
                container.taskRepository.add(
                    title = task.title,
                    notes = task.notes,
                    dueDate = task.dueDate,
                    isUrgent = task.isUrgent
                )
                onSaved()
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun HabitQuickAdd(container: AppContainer, onSaved: () -> Unit, onDismiss: () -> Unit) {
    val state = rememberHabitFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New habit")
    FormBody { HabitFormFields(state) }
    SheetActions(
        confirmLabel = "Add habit",
        enabled = state.isValid,
        onConfirm = {
            val habit: Habit = state.build()
            scope.launch {
                container.habitRepository.add(habit)
                onSaved()
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun EventQuickAdd(container: AppContainer, onSaved: () -> Unit, onDismiss: () -> Unit) {
    val state = rememberEventFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New event")
    FormBody { EventFormFields(state) }
    SheetActions(
        confirmLabel = "Add event",
        enabled = state.isValid,
        onConfirm = {
            val event: Event = state.build()
            scope.launch {
                container.eventRepository.add(event)
                onSaved()
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun ExpenseQuickAdd(
    container: AppContainer,
    categories: List<BudgetCategory>,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberExpenseFormState(null, categories.firstOrNull()?.id)
    val scope = rememberCoroutineScope()

    DialogTitle("New expense")
    if (categories.isEmpty()) {
        Text(
            text = "No categories yet. Open Orbit → Budget to create one first.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        FormBody { ExpenseFormFields(state, categories) }
    }
    SheetActions(
        confirmLabel = "Add expense",
        enabled = state.isValid && categories.isNotEmpty(),
        onConfirm = {
            val expense: Expense = state.build()
            scope.launch {
                container.budgetRepository.addExpense(
                    description = expense.description,
                    amount = expense.amount,
                    categoryId = expense.categoryId,
                    date = expense.date
                )
                onSaved()
            }
        },
        onDismiss = onDismiss
    )
}
