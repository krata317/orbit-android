package com.krata.orbit.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import com.krata.orbit.ui.components.SectionLabel
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember

/**
 * The privacy policy, written to describe exactly what the code does. Every statement here maps to
 * something in the app: the local Room database, the DataStore preferences file, the three declared
 * permissions, the calendar hand-off and the absence of any network access.
 */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val snackbarHostState = remember { SnackbarHostState() }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 32.dp)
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
                    Text(
                        text = "Privacy Policy",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = "Last updated: November 2026 · Applies to Orbit 2.0 and later",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OrbitCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Orbit is an offline organiser. It has no user accounts, no servers " +
                                    "and no network access. The information you enter is stored only on " +
                                    "your device and is never transmitted anywhere by Orbit.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item { SectionLabel("Details") }
            items(policySections) { section ->
                PolicySectionBlock(section)
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "Questions about this policy can be raised through the project's issue " +
                            "tracker at github.com/krata317/orbit-android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySectionBlock(section: PolicySection) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        section.body.forEach { paragraph ->
            Text(
                text = paragraph,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

private data class PolicySection(val title: String, val body: List<String>)

private val policySections = listOf(
    PolicySection(
        title = "What Orbit stores",
        body = listOf(
            "Everything you enter is kept in a database on your device: task titles, notes, due dates " +
                "and completion times; event titles, notes, dates, times, repeat rules and completion " +
                "state; habit names, schedules, check-in dates, best streaks and milestone achievements; " +
                "your monthly budget, spending categories and expense descriptions, amounts and dates.",
            "Orbit also stores a small set of preferences on the device: the display name you choose " +
                "during setup, your theme and accent colour, and your reminder settings."
        )
    ),
    PolicySection(
        title = "How that information is used",
        body = listOf(
            "The information is used solely to provide the features you are using — showing your lists, " +
                "calculating streaks and milestone progress, totalling your spending and scheduling the " +
                "reminders you ask for.",
            "Orbit does not profile you, does not build advertising audiences and does not use your data " +
                "to train any model."
        )
    ),
    PolicySection(
        title = "Where it is kept",
        body = listOf(
            "Data is stored locally in Android's private app storage, in a database file and a " +
                "preferences file that belong to Orbit. Other apps cannot read them.",
            "Orbit has no servers and makes no network requests. There is no cloud sync and no remote " +
                "backup operated by Orbit."
        )
    ),
    PolicySection(
        title = "Device backup",
        body = listOf(
            "Orbit allows Android's own backup mechanism to include its data. If backup is enabled on " +
                "your device and you are signed in to a Google account, Android may copy app data to " +
                "that account so it can be restored on a new device. That transfer is performed and " +
                "governed by Google, not by Orbit.",
            "You can turn this off in Android's system settings under Backup."
        )
    ),
    PolicySection(
        title = "Notifications",
        body = listOf(
            "Reminders are scheduled locally by Android's alarm system on your device. Orbit does not " +
                "use a push service and no notification content is sent to any server.",
            "Orbit asks for the notification permission so it can show reminders. If you decline it, " +
                "every other feature continues to work. You can revoke the permission at any time in " +
                "system settings.",
            "To restore reminders after a restart, Orbit also uses the boot-completed permission, and " +
                "optionally the exact-alarm permission so reminders arrive on time."
        )
    ),
    PolicySection(
        title = "Google Calendar",
        body = listOf(
            "When you choose to add an event to your calendar, Orbit hands that single event to your " +
                "calendar app using Android's standard insert request. The calendar app shows you the " +
                "entry and you decide whether to save it.",
            "Orbit does not request calendar permission and cannot read, modify or delete anything " +
                "already in your calendar. Once you save an entry, it is stored by your calendar " +
                "provider and is governed by that provider's privacy policy."
        )
    ),
    PolicySection(
        title = "Sharing and third parties",
        body = listOf(
            "Orbit does not share your information with anyone. There are no analytics libraries, no " +
                "advertising networks, no crash-reporting services and no third-party SDKs that collect " +
                "data.",
            "The app declares no internet permission, so it is technically unable to transmit your data."
        )
    ),
    PolicySection(
        title = "Retention and deletion",
        body = listOf(
            "Your data stays on the device until you remove it. You can delete individual items at any " +
                "time, clear completed tasks, or use Reset app in Profile to erase everything and " +
                "return Orbit to its first-run state.",
            "Uninstalling Orbit removes its database and preferences from the device. Copies held by " +
                "Android's device backup are managed by your Google account settings, not by Orbit."
        )
    ),
    PolicySection(
        title = "Security",
        body = listOf(
            "Orbit relies on the protection Android provides to all apps: each app's private storage " +
                "is isolated from other apps and is covered by the device's storage encryption when " +
                "encryption is enabled.",
            "Orbit does not add a separate password or its own encryption layer. Anyone who can unlock " +
                "your device can open the app and see its contents."
        )
    ),
    PolicySection(
        title = "Children",
        body = listOf(
            "Orbit is a general-purpose personal organiser and is not directed at children. Because the " +
                "app collects nothing and transmits nothing, it holds no information about any user " +
                "beyond what is stored on the device itself."
        )
    ),
    PolicySection(
        title = "Changes to this policy",
        body = listOf(
            "If a future version of Orbit changes how data is handled — for example by adding optional " +
                "sync — this policy will be updated before that version is released, and the change will " +
                "be described in the release notes.",
            "Continuing to use a later version means you accept the policy shipped with it."
        )
    )
)
