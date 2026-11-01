package com.krata.orbit.ui.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krata.orbit.data.model.BudgetCategory
import com.krata.orbit.data.model.HabitFrequency
import com.krata.orbit.data.model.Recurrence
import com.krata.orbit.ui.components.ChipRow
import com.krata.orbit.ui.components.DayToggle
import com.krata.orbit.ui.components.OptionChip
import com.krata.orbit.ui.components.OrbitTextField
import com.krata.orbit.ui.components.ToggleRow
import com.krata.orbit.util.shortLabel
import java.time.DayOfWeek

@Composable
fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun TaskFormFields(state: TaskFormState) {
    OrbitTextField(
        value = state.title,
        onValueChange = { state.title = it },
        label = "Task",
        placeholder = "What needs doing?",
        capitalization = KeyboardCapitalization.Sentences,
        isError = state.title.isBlank() && state.title.isNotEmpty()
    )
    OrbitTextField(
        value = state.notes,
        onValueChange = { state.notes = it },
        label = "Notes",
        placeholder = "Optional details",
        singleLine = false,
        maxLines = 3,
        imeAction = androidx.compose.ui.text.input.ImeAction.Default
    )
    ToggleRow(
        label = "Due today",
        description = "Turn off to keep this task in the undated list",
        checked = state.hasDueDate,
        onCheckedChange = { state.hasDueDate = it }
    )
    if (state.hasDueDate) {
        DateField(label = "Due", date = state.dueDate, onDateChange = { state.dueDate = it })
    }
    ToggleRow(
        label = "Mark as urgent",
        description = "Urgent tasks are pinned to the top of your list",
        checked = state.isUrgent,
        onCheckedChange = { state.isUrgent = it }
    )
}

@Composable
fun EventFormFields(state: EventFormState) {
    OrbitTextField(
        value = state.title,
        onValueChange = { state.title = it },
        label = "Event",
        placeholder = "What is happening?",
        capitalization = KeyboardCapitalization.Sentences
    )
    OrbitTextField(
        value = state.notes,
        onValueChange = { state.notes = it },
        label = "Notes",
        placeholder = "Optional description",
        singleLine = false,
        maxLines = 3,
        imeAction = androidx.compose.ui.text.input.ImeAction.Default
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        DateField(
            label = "Date",
            date = state.date,
            onDateChange = { state.date = it },
            modifier = Modifier.weight(1f)
        )
        TimeField(
            label = "Time",
            time = state.time,
            onTimeChange = { state.time = it },
            modifier = Modifier.weight(1f)
        )
    }

    FieldLabel("Duration")
    DurationRow(minutes = state.durationMinutes, onMinutesChange = { state.durationMinutes = it })

    FieldLabel("Repeats")
    ChipRow {
        Recurrence.entries.forEach { option ->
            OptionChip(
                label = when (option) {
                    Recurrence.NONE -> "Never"
                    Recurrence.DAILY -> "Daily"
                    Recurrence.WEEKLY -> "Weekly"
                    Recurrence.MONTHLY -> "Monthly"
                },
                selected = state.recurrence == option,
                onClick = { state.recurrence = option }
            )
        }
    }

    if (state.recurrence == Recurrence.WEEKLY) {
        FieldLabel("On")
        ChipRow {
            DayOfWeek.entries.forEach { day ->
                DayToggle(
                    label = day.shortLabel(),
                    selected = state.weekday == day.value,
                    onClick = { state.weekday = day.value }
                )
            }
        }
    }

    if (state.recurrence == Recurrence.MONTHLY) {
        FieldLabel("Days of the month")
        MonthDayGrid(selected = state.monthDays, onToggle = state::toggleMonthDay)
    }
}

@Composable
fun HabitFormFields(state: HabitFormState) {
    OrbitTextField(
        value = state.name,
        onValueChange = { state.name = it },
        label = "Habit",
        placeholder = "e.g. Read 20 pages",
        capitalization = KeyboardCapitalization.Sentences
    )

    FieldLabel("Frequency")
    ChipRow {
        HabitFrequency.entries.forEach { option ->
            OptionChip(
                label = option.name.lowercase().replaceFirstChar { it.uppercase() },
                selected = state.frequency == option,
                onClick = { state.frequency = option }
            )
        }
    }

    if (state.frequency == HabitFrequency.WEEKLY) {
        FieldLabel("Every")
        ChipRow {
            DayOfWeek.entries.forEach { day ->
                DayToggle(
                    label = day.shortLabel(),
                    selected = state.weekday == day.value,
                    onClick = { state.weekday = day.value }
                )
            }
        }
    }

    if (state.frequency == HabitFrequency.MONTHLY) {
        FieldLabel("Days of the month")
        MonthDayGrid(selected = state.monthDays, onToggle = state::toggleMonthDay)
    }

    Text(
        text = when (state.frequency) {
            HabitFrequency.DAILY -> "You will be asked to check in every day."
            HabitFrequency.WEEKLY -> "One check-in per week, on the day you picked."
            HabitFrequency.MONTHLY -> "Check-ins on the days of the month you picked."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun ExpenseFormFields(state: ExpenseFormState, categories: List<BudgetCategory>) {
    OrbitTextField(
        value = state.amountText,
        onValueChange = { input ->
            // Accept digits and a single decimal separator only.
            if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) {
                state.amountText = input
            }
        },
        label = "Amount",
        placeholder = "0",
        keyboardType = KeyboardType.Decimal,
        leadingIcon = null,
        isError = state.amountText.isNotEmpty() && state.amount == null,
        supportingText = if (state.amountText.isNotEmpty() && state.amount == null) {
            "Enter a valid amount"
        } else null
    )
    OrbitTextField(
        value = state.description,
        onValueChange = { state.description = it },
        label = "Description",
        placeholder = "e.g. Groceries at the market",
        capitalization = KeyboardCapitalization.Sentences
    )

    FieldLabel("Category")
    ChipRow {
        categories.forEach { category ->
            OptionChip(
                label = category.name,
                selected = state.categoryId == category.id,
                onClick = { state.categoryId = category.id }
            )
        }
    }

    DateField(label = "Date", date = state.date, onDateChange = { state.date = it })
}

@Composable
fun MonthDayGrid(selected: List<Int>, onToggle: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..31).chunked(7).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { day ->
                    DayToggle(
                        label = "$day",
                        selected = day in selected,
                        onClick = { onToggle(day) }
                    )
                }
            }
        }
    }
}
