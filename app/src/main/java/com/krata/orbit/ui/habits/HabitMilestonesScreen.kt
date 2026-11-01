package com.krata.orbit.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.ui.components.EmptyState
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.ProgressBar
import com.krata.orbit.ui.components.SectionLabel
import com.krata.orbit.ui.theme.orbitPalette
import com.krata.orbit.util.formatRelative

/**
 * Per-habit achievement page. Every milestone is listed in order; unlocked ones show the date they
 * were earned, the next one shows live progress, and later ones stay muted.
 */
@Composable
fun HabitMilestonesScreen(
    container: AppContainer,
    habitId: Long,
    onBack: () -> Unit
) {
    val viewModel: HabitMilestonesViewModel = viewModel(key = "milestones-$habitId") {
        HabitMilestonesViewModel(container, habitId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrbitIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        filled = false
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = "Milestones",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (state.habitName.isNotBlank()) {
                            Text(
                                text = state.habitName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    OrbitCard {
                        Row(modifier = Modifier.padding(18.dp)) {
                            MilestoneStat(
                                value = "${state.currentStreak}",
                                label = "Current streak",
                                modifier = Modifier.weight(1f)
                            )
                            MilestoneStat(
                                value = "${state.bestStreak}",
                                label = "Best streak",
                                modifier = Modifier.weight(1f)
                            )
                            MilestoneStat(
                                value = "${state.achievedCount}/${state.items.size}",
                                label = "Unlocked",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (state.isLoading) {
                item { }
            } else if (state.items.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "No milestones yet",
                        message = "Check in on this habit to start building a streak."
                    )
                }
            } else {
                item { SectionLabel("All milestones") }
                items(state.items, key = { it.days }) { item ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        MilestoneRow(item = item, currentStreak = state.currentStreak)
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MilestoneRow(item: MilestoneItem, currentStreak: Int) {
    val palette = MaterialTheme.orbitPalette
    val achieved = item.achievedOn != null

    OrbitCard {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MilestoneBadge(achieved = achieved, isNext = item.isNext)

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.days} days",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (achieved) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))

                when {
                    achieved -> Text(
                        text = "Earned ${item.achievedOn!!.formatRelative()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.success
                    )

                    item.isNext -> Column {
                        Text(
                            text = "$currentStreak of ${item.days} days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(progress = item.progress, height = 5)
                    }

                    else -> Text(
                        text = "Locked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** One shared trophy treatment for every milestone, as specified. */
@Composable
private fun MilestoneBadge(achieved: Boolean, isNext: Boolean) {
    val background = when {
        achieved -> MaterialTheme.colorScheme.primary
        isNext -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val tint = when {
        achieved -> MaterialTheme.colorScheme.onPrimary
        isNext -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}
