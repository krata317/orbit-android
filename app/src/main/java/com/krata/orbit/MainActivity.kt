package com.krata.orbit

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.notifications.OrbitNotifications
import com.krata.orbit.ui.navigation.OrbitAppNavigation
import com.krata.orbit.ui.onboarding.OnboardingScreen
import com.krata.orbit.ui.theme.OrbitTheme
import com.krata.orbit.util.ProfilePictureData
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val container: AppContainer by lazy { (application as OrbitApp).container }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Orbit works fully without notifications; nothing else to do here. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startTab = intent?.getStringExtra(OrbitNotifications.EXTRA_TAB)
        val openNoteEditor = intent?.getBooleanExtra(OrbitNotifications.EXTRA_OPEN_NOTE_EDITOR, false) == true

        setContent {
            // Collect as nullable so nothing is shown until DataStore has delivered its first value.
            // Without this gate a returning user would briefly see onboarding (or the wrong theme).
            val themeFlow = remember { container.preferences.theme.map<AppTheme, AppTheme?> { it } }
            val onboardedFlow = remember { container.preferences.hasOnboarded.map<Boolean, Boolean?> { it } }
            val usernameFlow = remember { container.preferences.username.map<String, String?> { it } }
            val theme by themeFlow.collectAsStateWithLifecycle(initialValue = null)
            val hasOnboarded by onboardedFlow.collectAsStateWithLifecycle(initialValue = null)
            val username by usernameFlow.collectAsStateWithLifecycle(initialValue = null)

            var permissionAsked by rememberSaveable { mutableStateOf(false) }

            OrbitTheme(theme = theme ?: AppTheme.DEFAULT) {
                val loadedTheme = theme
                val loadedOnboarded = hasOnboarded
                val loadedUsername = username
                if (loadedTheme == null || loadedOnboarded == null || loadedUsername == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    AppFlow(
                        container = container,
                        hasOnboarded = loadedOnboarded,
                        username = loadedUsername,
                        startTab = startTab,
                        openNoteEditorOnStart = openNoteEditor,
                        onOnboardingFinished = { name, picture ->
                            container.appScope.launch {
                                container.preferences.completeOnboarding(name, picture)
                            }
                        },
                        onEnterMain = {
                            if (!permissionAsked) {
                                permissionAsked = true
                                requestNotificationPermissionIfNeeded()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private enum class AppStage { ONBOARDING, MAIN }

@Composable
private fun AppFlow(
    container: AppContainer,
    hasOnboarded: Boolean,
    username: String,
    startTab: String?,
    openNoteEditorOnStart: Boolean,
    onOnboardingFinished: (String, ProfilePictureData?) -> Unit,
    onEnterMain: () -> Unit
) {
    val stage = if (hasOnboarded) AppStage.MAIN else AppStage.ONBOARDING

    LaunchedEffect(stage) {
        if (stage == AppStage.MAIN) onEnterMain()
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(220)) },
        label = "app_stage"
    ) { current ->
        when (current) {
            AppStage.ONBOARDING -> OnboardingScreen(onComplete = onOnboardingFinished)
            AppStage.MAIN -> OrbitAppNavigation(
                container = container,
                username = username,
                startTab = startTab ?: "home",
                openNoteEditorOnStart = openNoteEditorOnStart
            )
        }
    }
}
