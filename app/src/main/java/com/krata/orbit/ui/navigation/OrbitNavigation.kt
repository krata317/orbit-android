package com.krata.orbit.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.krata.orbit.AppContainer
import com.krata.orbit.ui.budget.BudgetScreen
import com.krata.orbit.ui.events.EventsScreen
import com.krata.orbit.ui.habits.HabitMilestonesScreen
import com.krata.orbit.ui.habits.HabitsScreen
import com.krata.orbit.ui.home.HomeScreen
import com.krata.orbit.ui.notes.NEW_NOTE_ID
import com.krata.orbit.ui.notes.NoteEditorScreen
import com.krata.orbit.ui.notes.NotesBinScreen
import com.krata.orbit.ui.notes.NotesScreen
import com.krata.orbit.ui.profile.PrivacyPolicyScreen
import com.krata.orbit.ui.profile.ProfileScreen
import com.krata.orbit.ui.profile.TermsOfServiceScreen

/**
 * Height the floating bar occupies above the system navigation bar: 24dp outer padding + 16dp
 * container padding + a 46dp item. Used to keep both scrolling content and snackbars clear of it.
 */
val NavigationBarClearance = 86.dp

/** Bottom padding every scrolling tab must reserve so content clears the floating navigation bar. */
val NavigationBarContentPadding = NavigationBarClearance + 22.dp

/** Full-screen destinations that are pushed on top of a tab and hide the navigation bar. */
const val PRIVACY_ROUTE = "privacy"
const val TERMS_ROUTE = "terms"
const val HABIT_MILESTONES_ROUTE = "habit_milestones"
const val NOTES_BIN_ROUTE = "notes_bin"
const val NOTE_EDITOR_ROUTE = "note_editor"

enum class OrbitTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    Notes("notes", "Notes", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    Events("events", "Events", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    Habits("habits", "Habits", Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    Budget("budget", "Budget", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    Profile("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person);

    companion object {
        fun fromRoute(route: String?): OrbitTab =
            entries.firstOrNull { it.route == route } ?: Home
    }
}

@Composable
fun OrbitAppNavigation(
    container: AppContainer,
    username: String,
    startTab: String,
    openNoteEditorOnStart: Boolean = false
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(Unit) {
        if (openNoteEditorOnStart) {
            navController.navigate("$NOTE_EDITOR_ROUTE/$NEW_NOTE_ID")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startTab,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(180)) },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) }
        ) {
            composable(OrbitTab.Home.route) {
                HomeScreen(
                    container = container,
                    username = username,
                    onOpenTab = { navController.navigateToTab(it) },
                    onOpenNote = { navController.navigate("$NOTE_EDITOR_ROUTE/$NEW_NOTE_ID") }
                )
            }
            composable(OrbitTab.Notes.route) {
                NotesScreen(
                    container = container,
                    onOpenNote = { noteId -> navController.navigate("$NOTE_EDITOR_ROUTE/$noteId") },
                    onOpenBin = { navController.navigate(NOTES_BIN_ROUTE) }
                )
            }
            composable(NOTES_BIN_ROUTE) {
                NotesBinScreen(
                    container = container,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "$NOTE_EDITOR_ROUTE/{noteId}",
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) { entry ->
                NoteEditorScreen(
                    container = container,
                    noteId = entry.arguments?.getLong("noteId") ?: NEW_NOTE_ID,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(OrbitTab.Events.route) {
                EventsScreen(container = container)
            }
            composable(OrbitTab.Habits.route) {
                HabitsScreen(
                    container = container,
                    onOpenMilestones = { habitId ->
                        navController.navigate("$HABIT_MILESTONES_ROUTE/$habitId")
                    }
                )
            }
            composable(OrbitTab.Budget.route) {
                BudgetScreen(container = container)
            }
            composable(OrbitTab.Profile.route) {
                ProfileScreen(
                    container = container,
                    onOpenPrivacy = { navController.navigate(PRIVACY_ROUTE) },
                    onOpenTerms = { navController.navigate(TERMS_ROUTE) }
                )
            }
            composable(PRIVACY_ROUTE) {
                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
            }
            composable(TERMS_ROUTE) {
                TermsOfServiceScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = "$HABIT_MILESTONES_ROUTE/{habitId}",
                arguments = listOf(navArgument("habitId") { type = NavType.LongType })
            ) { entry ->
                HabitMilestonesScreen(
                    container = container,
                    habitId = entry.arguments?.getLong("habitId") ?: 0L,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        val onTabRoute = currentRoute == null || currentRoute in OrbitTab.entries.map { it.route }
        if (onTabRoute) {
            OrbitNavigationBar(
                currentRoute = currentRoute,
                onSelect = { tab -> navController.navigateToTab(tab) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            )
        }
    }
}

private fun NavHostController.navigateToTab(tab: OrbitTab) {
    navigate(tab.route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Floating pill navigation. The selected destination expands to show its label, which keeps six
 * destinations readable on narrow screens without resorting to icon-only affordances.
 */
@Composable
fun OrbitNavigationBar(
    currentRoute: String?,
    onSelect: (OrbitTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .shadow(elevation = 18.dp, shape = RoundedCornerShape(26.dp), clip = false)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OrbitTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            val background by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = tween(220),
                label = "nav_item_bg"
            )
            val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant

            Row(
                modifier = Modifier
                    .animateContentSize(animationSpec = tween(220))
                    .clip(RoundedCornerShape(20.dp))
                    .background(background)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics {
                        this.selected = selected
                    }
                    .padding(
                        horizontal = if (selected) 14.dp else 10.dp,
                        vertical = 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                AnimatedVisibility(
                    visible = selected,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(80))
                ) {
                    Row {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
