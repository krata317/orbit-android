package com.krata.orbit.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.krata.orbit.AppContainer
import com.krata.orbit.OrbitApp
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.Event
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Habit
import com.krata.orbit.data.model.Task
import com.krata.orbit.ui.forms.EventFormFields
import com.krata.orbit.ui.forms.ExpenseFormFields
import com.krata.orbit.ui.forms.HabitFormFields
import com.krata.orbit.ui.forms.TaskFormFields
import com.krata.orbit.ui.forms.rememberEventFormState
import com.krata.orbit.ui.forms.rememberExpenseFormState
import com.krata.orbit.ui.forms.rememberHabitFormState
import com.krata.orbit.ui.forms.rememberTaskFormState
import com.krata.orbit.ui.theme.OrbitTheme
import com.styropyr0.prismal.PrismalBackdrop
import com.styropyr0.prismal.PrismalGlassSurface
import com.styropyr0.prismal.components.PrismalGlassButton
import com.styropyr0.prismal.shapes.PrismalRoundedRectangle
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Transparent, dialog-styled activity launched by the widgets. It hosts the same form components the
 * in-app sheets use, so widget entries get identical validation and land in the same database.
 *
 * The dialog uses Prismal liquid glass (from the vendored PrismalAGSL library) so the widget flow
 * shares the widgets' glass look. The main app screens keep their own theme. The window is always
 * rendered in Orbit's default dark appearance to match the widgets that launched it.
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as OrbitApp).container
        val kind = intent?.getStringExtra(WidgetContract.EXTRA_QUICK_ADD_KIND)
            ?: WidgetContract.KIND_TASK

        setContent {
            OrbitTheme(theme = AppTheme.DEFAULT) {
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

/**
 * Neutral, colourless ambient backdrop that Prismal's glass panel blurs and refracts. It is only a
 * light dimming scrim, so the launcher behind the translucent window stays visible through the
 * glass.
 */
@Composable
private fun AmbientBackdrop() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun orb(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                val center = Offset(size.width * cx, size.height * cy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
            val r = maxOf(size.width, size.height)
            orb(0.12f, 0.08f, r * 0.55f, Color.White, 0.10f)
            orb(0.92f, 0.14f, r * 0.45f, Color(0xFFD8D8DC), 0.07f)
            orb(0.84f, 0.94f, r * 0.55f, Color.White, 0.08f)
            orb(0.06f, 0.92f, r * 0.42f, Color(0xFFD8D8DC), 0.05f)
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

    val backdrop = rememberPrismalGlassLayer()
    val density = LocalDensity.current

    // No entrance animation: the dialog appears immediately, so the launcher behind it never
    // performs a visible transition.
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val dialogMaxHeight = this.maxHeight * 0.86f

        // Ambient backdrop: gives the glass something to blur and refract, and doubles as the
        // tap-outside-to-dismiss area.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .prismalGlassLayer(backdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AmbientBackdrop()
        }

        // Glass form panel drawn by Prismal's liquid glass pipeline: colourless and very
        // transparent so it reads as real glass over whatever is behind the window.
        PrismalGlassSurface(
            backdrop = backdrop,
            shape = { PrismalRoundedRectangle(30.dp) },
            tint = Color(0xFF0A0A0B),
            tintAlpha = 0.22f,
            blurRadius = 12.dp,
            refractionHeightPx = with(density) { 18.dp.toPx() },
            refractionAmountPx = with(density) { 34.dp.toPx() },
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = dialogMaxHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // Lighten the form outlines and secondary text so fields stay legible on dark glass.
            val glassColors = MaterialTheme.colorScheme.copy(
                outlineVariant = Color.White.copy(alpha = 0.26f),
                outline = Color.White.copy(alpha = 0.45f),
                onSurfaceVariant = Color.White.copy(alpha = 0.74f)
            )
            MaterialTheme(colorScheme = glassColors) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 26.dp)
                ) {
                    when (kind) {
                        WidgetContract.KIND_HABIT ->
                            HabitQuickAdd(container, backdrop, onSaved, onDismiss)
                        WidgetContract.KIND_EVENT ->
                            EventQuickAdd(container, backdrop, onSaved, onDismiss)
                        WidgetContract.KIND_EXPENSE ->
                            ExpenseQuickAdd(container, backdrop, categories, onSaved, onDismiss)
                        else -> TaskQuickAdd(container, backdrop, onSaved, onDismiss)
                    }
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
    backdrop: PrismalBackdrop,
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
        PrismalGlassButton(
            onClick = onDismiss,
            backdrop = backdrop,
            modifier = Modifier.weight(1f),
            height = 48.dp,
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
        PrismalGlassButton(
            onClick = { if (enabled) onConfirm() },
            backdrop = backdrop,
            modifier = Modifier.weight(1f),
            height = 48.dp,
            isInteractive = enabled,
            tint = Color.White,
            tintAlpha = if (enabled) 0.16f else 0.04f,
            contentPadding = PaddingValues(horizontal = 12.dp),
            hapticFeedback = enabled
        ) {
            Text(
                text = confirmLabel,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.45f)
            )
        }
    }
}

@Composable
private fun TaskQuickAdd(
    container: AppContainer,
    backdrop: PrismalBackdrop,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTaskFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New task")
    FormBody { TaskFormFields(state) }
    SheetActions(
        backdrop = backdrop,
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
private fun HabitQuickAdd(
    container: AppContainer,
    backdrop: PrismalBackdrop,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberHabitFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New habit")
    FormBody { HabitFormFields(state) }
    SheetActions(
        backdrop = backdrop,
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
private fun EventQuickAdd(
    container: AppContainer,
    backdrop: PrismalBackdrop,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberEventFormState(null)
    val scope = rememberCoroutineScope()

    DialogTitle("New event")
    FormBody { EventFormFields(state) }
    SheetActions(
        backdrop = backdrop,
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
    backdrop: PrismalBackdrop,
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
        backdrop = backdrop,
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
