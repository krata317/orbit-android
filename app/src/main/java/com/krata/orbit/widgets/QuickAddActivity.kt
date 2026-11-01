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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OrbitApp).container
        val kind = intent?.getStringExtra(WidgetContract.EXTRA_QUICK_ADD_KIND)
            ?: WidgetContract.KIND_TASK

        setContent {
            val theme by container.preferences.theme.collectAsStateWithLifecycle(AppTheme.DARK)
            val accent by container.preferences.accent.collectAsStateWithLifecycle(AccentColor.BLUE)
            OrbitTheme(appTheme = theme, accent = accent) {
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

    androidx.compose.runtime.LaunchedEffect(Unit) {
        categories = container.budgetRepository.observeCategories().first()
    }

    // Slides in once on open so the transition from the launcher feels continuous.
    var shown by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown = true }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val sheetMaxHeight = this.maxHeight * 0.92f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        androidx.compose.animation.AnimatedVisibility(
            visible = shown,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = androidx.compose.animation.slideInVertically(
                animationSpec = androidx.compose.animation.core.tween(260),
                initialOffsetY = { it / 3 }
            ) + androidx.compose.animation.fadeIn(
                animationSpec = androidx.compose.animation.core.tween(200)
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
                ) {
                    SheetGrabber()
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
}

/** Drag affordance so the sheet reads as a sheet even though it cannot be dragged. */
@Composable
private fun SheetGrabber() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
        )
    }
}

@Composable
private fun SheetTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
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

    SheetTitle("New task")
    TaskFormFields(state)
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

    SheetTitle("New habit")
    HabitFormFields(state)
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

    SheetTitle("New event")
    EventFormFields(state)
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

    SheetTitle("New expense")
    if (categories.isEmpty()) {
        Text(
            text = "No categories yet. Open Orbit → Budget to create one first.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        ExpenseFormFields(state, categories)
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
