package com.krata.orbit.ui.profile

import androidx.compose.runtime.Composable

/**
 * Terms of Service, written to match how Orbit actually works: an offline app with no accounts,
 * local-only data, optional reminders and a calendar hand-off to the user's own calendar app.
 */
@Composable
fun TermsOfServiceScreen(onBack: () -> Unit) {
    LegalDocumentScreen(
        title = "Terms of Service",
        lastUpdated = "Last updated: December 2026 · Applies to Orbit 3.0 and later",
        intro = "Orbit is an offline personal organiser that runs entirely on your device. These " +
            "terms explain the agreement between you and Orbit when you install or use the app. " +
            "By using Orbit, you agree to these terms. If you do not agree, please do not use the app.",
        sections = termsSections,
        footer = "Questions about these terms can be raised through the project's issue tracker at " +
            "github.com/krata317/orbit-android.",
        onBack = onBack
    )
}

private val termsSections = listOf(
    LegalSection(
        title = "Using Orbit",
        body = listOf(
            "Orbit is a personal organiser for tasks, notes, events, habits and budgeting. You may use it for " +
                "personal, lawful purposes. You are responsible for the information you enter and for " +
                "how you use it.",
            "Budget totals, streaks and reminders are provided for personal organisation only and are " +
                "not financial, medical, legal or other professional advice."
        )
    ),
    LegalSection(
        title = "No account",
        body = listOf(
            "Orbit has no accounts, sign-in or subscription. You do not need to share any personal " +
                "details with us. The display name you enter stays on your device and can be changed " +
                "or removed at any time."
        )
    ),
    LegalSection(
        title = "Your data and backups",
        body = listOf(
            "Everything you enter is stored only on your device, and you are in control of it: you can " +
                "delete individual items, clear completed tasks, reset the app or uninstall it.",
            "Deleted notes move to a recycle bin on your device and are permanently removed after 7 " +
                "days. You can restore them, delete them permanently or empty the recycle bin before " +
                "then. Orbit cannot recover notes once they are permanently deleted.",
            "Orbit does not keep a copy of your data, so it cannot recover information that is deleted " +
                "or lost. If Android's backup is enabled on your device, your data may be included in " +
                "your own Google backup as described in the Privacy Policy. You are responsible for " +
                "keeping any backups you need."
        )
    ),
    LegalSection(
        title = "Reminders",
        body = listOf(
            "Reminders depend on Android's alarm system, your device settings and battery " +
                "optimisation. They are provided as a convenience and may be delayed or not delivered.",
            "Do not rely on Orbit reminders for critical or time-sensitive matters. You can switch " +
                "reminders off or change their timing at any time in Profile."
        )
    ),
    LegalSection(
        title = "Adding events to your calendar",
        body = listOf(
            "When you choose to add an event to your calendar, Orbit passes that event to a calendar " +
                "app on your device. The calendar app and any account it syncs with are governed by " +
                "their own terms and privacy policies.",
            "Orbit does not read or change anything already in your calendar, and it cannot confirm " +
                "whether you save the entry in your calendar app."
        )
    ),
    LegalSection(
        title = "Availability and changes",
        body = listOf(
            "Orbit is provided free of charge, as it is and as available. Features may be added, " +
                "changed or removed in future versions, and the app may be updated through new releases.",
            "We do not promise that the app will always be available, error-free or suitable for every " +
                "purpose."
        )
    ),
    LegalSection(
        title = "Open-source license",
        body = listOf(
            "Orbit is open-source software released under the MIT License. Nothing in these terms " +
                "limits the rights granted to you under that license."
        )
    ),
    LegalSection(
        title = "Limitation of liability",
        body = listOf(
            "To the extent permitted by law, the Orbit project and its contributors are not liable for " +
                "any loss or damage arising from your use of the app, including lost or inaccurate " +
                "data, missed reminders or missed calendar entries."
        )
    ),
    LegalSection(
        title = "Ending use",
        body = listOf(
            "You may stop using Orbit at any time by uninstalling it. You can also use Reset app in " +
                "Profile to erase your data and return Orbit to its first-run state."
        )
    ),
    LegalSection(
        title = "Changes to these terms",
        body = listOf(
            "If a future version of Orbit changes how the app works in a way that affects these terms, " +
                "the terms will be updated before that version is released and the date above will " +
                "change.",
            "Continuing to use a later version means you accept the updated terms."
        )
    )
)
