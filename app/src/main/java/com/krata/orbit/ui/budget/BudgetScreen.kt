package com.krata.orbit.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.CategoryIcon
import com.krata.orbit.data.model.Expense
import com.krata.orbit.data.model.Money
import com.krata.orbit.data.model.MoneyFormat
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.KeyValueRow
import com.krata.orbit.ui.components.OrbitBottomSheet
import com.krata.orbit.ui.components.OrbitButton
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.OrbitTextField
import com.krata.orbit.ui.components.ProgressBar
import com.krata.orbit.ui.components.ScreenHeader
import com.krata.orbit.ui.components.SectionLabel
import com.krata.orbit.ui.components.Tag
import com.krata.orbit.ui.components.asPercentLabel
import com.krata.orbit.ui.navigation.NavigationBarContentPadding
import com.krata.orbit.ui.sheets.ExpenseSheet
import com.krata.orbit.ui.theme.orbitPalette
import com.krata.orbit.util.formatMonthYear
import com.krata.orbit.util.formatRelative
import kotlinx.coroutines.launch
import java.time.YearMonth

@Composable
fun BudgetScreen(container: AppContainer) {
    val viewModel: BudgetViewModel = viewModel { BudgetViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val palette = MaterialTheme.orbitPalette

    var showAddExpense by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }
    var showBudgetEditor by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<BudgetCategory?>(null) }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = NavigationBarContentPadding)
        ) {
            item {
                ScreenHeader(
                    title = "Budget",
                    subtitle = state.month.formatMonthYear(),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = viewModel::showPreviousMonth) {
                                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                            }
                            IconButton(onClick = viewModel::showNextMonth) {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
                            }
                        }
                    }
                )
            }

            // --- Summary ---
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                    OrbitCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Remaining",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = MoneyFormat.format(state.remaining),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (state.overBudget) palette.danger
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Tag(
                                    text = "${state.budget.progress.asPercentLabel()} used",
                                    container = if (state.overBudget) palette.urgentSurface
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    content = if (state.overBudget) palette.danger
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            ProgressBar(
                                progress = state.budget.progress,
                                color = if (state.overBudget) palette.danger
                                else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                MiniStat("Budget", MoneyFormat.format(state.budget.amount))
                                MiniStat("Spent", MoneyFormat.format(state.spent))
                                MiniStat("Entries", "${state.expenses.size}")
                            }
                            if (state.overBudget) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "You are ${MoneyFormat.format(state.spent - state.budget.amount)} over budget this month.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.danger
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrbitButton(
                        text = "Add expense",
                        onClick = { showAddExpense = true },
                        icon = Icons.Outlined.Add,
                        modifier = Modifier.weight(1f)
                    )
                    OrbitOutlinedButton(
                        text = "Adjust",
                        onClick = { showBudgetEditor = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // --- Categories ---
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BY CATEGORY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OrbitIconButton(
                        icon = Icons.Outlined.MoreHoriz,
                        contentDescription = "Manage categories",
                        onClick = { showCategories = true }
                    )
                }
            }

            val breakdown = state.categoryBreakdown
            if (breakdown.isEmpty()) {
                item {
                    Text(
                        text = "No spending recorded this month.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            } else {
                items(breakdown, key = { "cat-${it.first.id}" }) { (category, amount) ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        CategoryRow(
                            category = category,
                            amount = amount,
                            total = state.spent
                        )
                    }
                }
            }

            // --- Expenses ---
            item { SectionLabel("Expenses") }

            if (state.expenses.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Payments,
                        title = "No expenses yet",
                        message = "Add an expense to track this month.",
                        actionLabel = "Add expense",
                        onAction = { showAddExpense = true }
                    )
                }
            } else {
                items(state.expenses, key = { "expense-${it.id}" }) { expense ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        ExpenseRow(
                            expense = expense,
                            onClick = { editingExpense = expense },
                            onDelete = { deletingExpense = expense }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddExpense) {
        ExpenseSheet(
            existing = null,
            categories = state.categories,
            onDismiss = { showAddExpense = false },
            onSubmit = { expense ->
                viewModel.addExpense(expense)
                showAddExpense = false
                scope.launch { snackbarHostState.showSnackbar("Expense added") }
            }
        )
    }

    editingExpense?.let { expense ->
        ExpenseSheet(
            existing = expense,
            categories = state.categories,
            onDismiss = { editingExpense = null },
            onSubmit = { updated ->
                viewModel.updateExpense(updated)
                editingExpense = null
                scope.launch { snackbarHostState.showSnackbar("Expense updated") }
            }
        )
    }

    deletingExpense?.let { expense ->
        ConfirmDialog(
            title = "Delete expense?",
            message = "\"${expense.description}\" (${MoneyFormat.format(expense.amount)}) will be removed.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteExpense(expense)
                deletingExpense = null
                scope.launch { snackbarHostState.showSnackbar("Expense deleted") }
            },
            onDismiss = { deletingExpense = null }
        )
    }

    if (showBudgetEditor) {
        BudgetAmountSheet(
            current = state.budget.amount,
            month = state.month,
            onDismiss = { showBudgetEditor = false },
            onConfirm = { amount ->
                viewModel.setBudget(amount)
                showBudgetEditor = false
                scope.launch { snackbarHostState.showSnackbar("Budget updated") }
            }
        )
    }

    if (showCategories) {
        CategoryManagerSheet(
            categories = state.categories,
            onDismiss = { showCategories = false },
            onAdd = { name -> viewModel.addCategory(name) },
            onDelete = { category -> deletingCategory = category }
        )
    }

    deletingCategory?.let { category ->
        ConfirmDialog(
            title = "Delete category?",
            message = "Expenses already filed under \"${category.name}\" stay in your history but become uncategorised.",
            confirmLabel = "Delete",
            onConfirm = {
                viewModel.deleteCategory(category)
                deletingCategory = null
            },
            onDismiss = { deletingCategory = null }
        )
    }
}

// --- Building blocks ---

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CategoryRow(category: BudgetCategory, amount: Money, total: Money) {
    val share = if (total.minor <= 0) 0f else (amount.major / total.major).toFloat()
    OrbitCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon.vector(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = MoneyFormat.format(amount),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(progress = share, height = 5)
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, onClick: () -> Unit, onDelete: () -> Unit) {
    OrbitCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${expense.categoryName} · ${expense.date.formatRelative()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = MoneyFormat.format(expense.amount),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete ${expense.description}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BudgetAmountSheet(
    current: Money,
    month: YearMonth,
    onDismiss: () -> Unit,
    onConfirm: (Money) -> Unit
) {
    var text by remember { mutableStateOf((current.minor / 100).toString()) }
    val parsed = Money.parse(text)

    OrbitBottomSheet(
        title = "Monthly budget",
        subtitle = month.formatMonthYear(),
        onDismiss = onDismiss,
        primaryActionLabel = "Save",
        onPrimaryAction = { parsed?.let(onConfirm) },
        primaryActionEnabled = parsed != null && parsed.minor > 0,
        secondaryActionLabel = "Cancel",
        onSecondaryAction = onDismiss
    ) {
        OrbitTextField(
            value = text,
            onValueChange = { input ->
                if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) text = input
            },
            label = "Amount",
            keyboardType = KeyboardType.Decimal,
            isError = text.isNotEmpty() && parsed == null,
            supportingText = if (text.isNotEmpty() && parsed == null) "Enter a valid amount" else null
        )
        Text(
            text = "This applies to ${month.formatMonthYear()} only. Other months keep their own budget.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CategoryManagerSheet(
    categories: List<BudgetCategory>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (BudgetCategory) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    OrbitBottomSheet(
        title = "Categories",
        onDismiss = onDismiss,
        primaryActionLabel = "Done",
        onPrimaryAction = onDismiss,
        // The input row sits outside the scrolling region so it stays put while the list scrolls
        // and so focusing it never fights the sheet's own drag handling.
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OrbitTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "New category",
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                OrbitIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Add category",
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAdd(newName)
                            newName = ""
                        }
                    }
                )
            }
        }
    ) {
        categories.forEach { category ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDelete(category) }) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete ${category.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Deleting a category keeps existing expenses but leaves them uncategorised.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun CategoryIcon.vector(): ImageVector = when (this) {
    CategoryIcon.FOOD -> Icons.Outlined.Restaurant
    CategoryIcon.SHOPPING -> Icons.Outlined.ShoppingBag
    CategoryIcon.CART -> Icons.Outlined.ShoppingCart
    CategoryIcon.BILLS -> Icons.AutoMirrored.Outlined.ReceiptLong
    CategoryIcon.ENTERTAINMENT -> Icons.Outlined.Movie
    CategoryIcon.TRANSPORT -> Icons.Outlined.DirectionsCar
    CategoryIcon.HEALTH -> Icons.Outlined.FavoriteBorder
    CategoryIcon.EDUCATION -> Icons.Outlined.School
    CategoryIcon.OTHER -> Icons.Outlined.Payments
}
