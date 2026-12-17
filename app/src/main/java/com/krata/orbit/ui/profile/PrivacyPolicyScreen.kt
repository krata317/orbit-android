package com.krata.orbit.ui.profile

import androidx.compose.runtime.Composable

/**
 * The privacy policy, written to describe exactly what the code does. Every statement here maps to
 * something in the app: the local Room database, the DataStore preferences file, the declared
 * permissions, profile photo storage, the calendar hand-off and the absence of any network access.
 */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = "Privacy Policy",
        lastUpdated = "Last updated: December 2026 · Applies to Orbit 3.0 and later",
        intro = "Orbit is an offline organiser. It has no user accounts, no servers and no network " +
            "access. The information you enter is stored only on your device and is never " +
            "transmitted anywhere by Orbit.",
        sections = privacySections,
        footer = "Questions about this policy can be raised through the project's issue tracker at " +
            "github.com/krata317/orbit-android.",
        onBack = onBack
    )
}

private val privacySections = listOf(
    LegalSection(
        title = "What Orbit stores",
        body = listOf(
            "Everything you enter is kept in a database on your device: task titles, notes, due dates " +
                "and completion times; note titles and formatted text bodies; event titles, notes, " +
                "dates, times, repeat rules and completion state; habit names, schedules, check-in " +
                "dates, best streaks and milestone achievements; your monthly budget, spending " +
                "categories and expense descriptions, amounts and dates.",
            "Orbit also stores a small set of preferences on the device: the display name you choose " +
                "during setup or in Profile, your selected theme, and your reminder settings. " +
                "If you choose a profile photo, the image file is saved in Orbit's private app " +
                "storage on your device; it is never uploaded anywhere."
        )
    ),
    LegalSection(
        title = "How that information is used",
        body = listOf(
            "The information is used solely to provide the features you are using — showing your lists, " +
                "calculating streaks and milestone progress, totalling your spending and scheduling the " +
                "reminders you ask for.",
            "Orbit does not profile you, does not build advertising audiences and does not use your data " +
                "to train any model."
        )
    ),
    LegalSection(
        title = "Where it is kept",
        body = listOf(
            "Data is stored locally in Android's private app storage, in a database file and a " +
                "preferences file that belong to Orbit. Other apps cannot read them.",
            "Orbit has no servers and makes no network requests. There is no cloud sync and no remote " +
                "backup operated by Orbit."
        )
    ),
    LegalSection(
        title = "Notes and the recycle bin",
        body = listOf(
            "Notes are text-only and stored in the same local database as the rest of your data. " +
                "Text formatting is saved alongside the text; Orbit does not store images, audio or " +
                "video in notes.",
            "When you delete a note it moves to the recycle bin on your device. Deleted notes are " +
                "kept for 7 days and then permanently deleted automatically. Before then you can " +
                "restore a note, delete it permanently, or empty the recycle bin yourself."
        )
    ),
    LegalSection(
        title = "Device backup",
        body = listOf(
            "Orbit allows Android's own backup mechanism to include its data. If backup is enabled on " +
                "your device and you are signed in to a Google account, Android may copy app data to " +
                "that account so it can be restored on a new device. That transfer is performed and " +
                "governed by Google, not by Orbit.",
            "You can turn this off in Android's system settings under Backup."
        )
    ),
    LegalSection(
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
    LegalSection(
        title = "Photos",
        body = listOf(
            "Orbit asks for permission to read images on your device only when you choose a profile " +
                "photo. If you decline, the default avatar stays and every other feature continues " +
                "to work.",
            "The photo you pick is copied into Orbit's private app storage and used only as your " +
                "profile picture. Orbit does not browse your gallery, and your photo is never " +
                "uploaded anywhere."
        )
    ),
    LegalSection(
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
    LegalSection(
        title = "Sharing and third parties",
        body = listOf(
            "Orbit does not share your information with anyone. There are no analytics libraries, no " +
                "advertising networks, no crash-reporting services and no third-party SDKs that collect " +
                "data.",
            "The app declares no internet permission, so it is technically unable to transmit your data."
        )
    ),
    LegalSection(
        title = "Retention and deletion",
        body = listOf(
            "Your data stays on the device until you remove it. You can delete individual items at any " +
                "time, remove your profile photo in Profile (which permanently deletes its file), " +
                "clear completed tasks, empty the notes recycle bin (deleted notes are also removed " +
                "automatically after 7 days), or use Reset app in Profile to erase everything and " +
                "return Orbit to its first-run state.",
            "Uninstalling Orbit removes its database and preferences from the device. Copies held by " +
                "Android's device backup are managed by your Google account settings, not by Orbit."
        )
    ),
    LegalSection(
        title = "Security",
        body = listOf(
            "Orbit relies on the protection Android provides to all apps: each app's private storage " +
                "is isolated from other apps and is covered by the device's storage encryption when " +
                "encryption is enabled.",
            "Orbit does not add a separate password or its own encryption layer. Anyone who can unlock " +
                "your device can open the app and see its contents."
        )
    ),
    LegalSection(
        title = "Children",
        body = listOf(
            "Orbit is a general-purpose personal organiser and is not directed at children. Because the " +
                "app collects nothing and transmits nothing, it holds no information about any user " +
                "beyond what is stored on the device itself."
        )
    ),
    LegalSection(
        title = "Changes to this policy",
        body = listOf(
            "If a future version of Orbit changes how data is handled — for example by adding optional " +
                "sync — this policy will be updated before that version is released, and the change will " +
                "be described in the release notes.",
            "Continuing to use a later version means you accept the policy shipped with it."
        )
    )
)
