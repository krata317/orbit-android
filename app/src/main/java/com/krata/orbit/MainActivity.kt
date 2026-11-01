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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krata.orbit.data.model.AccentColor
import com.krata.orbit.data.model.AppTheme
import com.krata.orbit.notifications.OrbitNotifications
import com.krata.orbit.ui.navigation.OrbitAppNavigation
import com.krata.orbit.ui.onboarding.OnboardingScreen
import com.krata.orbit.ui.onboarding.SplashScreen
import com.krata.orbit.ui.theme.OrbitTheme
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

        setContent {
            val theme by container.preferences.theme.collectAsStateWithLifecycle(AppTheme.DARK)
            val accent by container.preferences.accent.collectAsStateWithLifecycle(AccentColor.BLUE)
            val hasOnboarded by container.preferences.hasOnboarded.collectAsStateWithLifecycle(false)
            val username by container.preferences.username.collectAsStateWithLifecycle("")

            var splashFinished by rememberSaveable { mutableStateOf(false) }
            var permissionAsked by rememberSaveable { mutableStateOf(false) }

            OrbitTheme(appTheme = theme, accent = accent) {
                AppFlow(
                    container = container,
                    splashFinished = splashFinished,
                    hasOnboarded = hasOnboarded,
                    username = username,
                    startTab = startTab,
                    onSplashFinished = { splashFinished = true },
                    onOnboardingFinished = { name ->
                        container.appScope.launch { container.preferences.completeOnboarding(name) }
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

private enum class AppStage { SPLASH, ONBOARDING, MAIN }

@Composable
private fun AppFlow(
    container: AppContainer,
    splashFinished: Boolean,
    hasOnboarded: Boolean,
    username: String,
    startTab: String?,
    onSplashFinished: () -> Unit,
    onOnboardingFinished: (String) -> Unit,
    onEnterMain: () -> Unit
) {
    val stage = when {
        !splashFinished -> AppStage.SPLASH
        !hasOnboarded -> AppStage.ONBOARDING
        else -> AppStage.MAIN
    }

    LaunchedEffect(stage) {
        if (stage == AppStage.MAIN) onEnterMain()
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(220)) },
        label = "app_stage"
    ) { current ->
        when (current) {
            AppStage.SPLASH -> SplashScreen(onFinished = onSplashFinished)
            AppStage.ONBOARDING -> OnboardingScreen(onComplete = onOnboardingFinished)
            AppStage.MAIN -> OrbitAppNavigation(
                container = container,
                username = username,
                startTab = startTab ?: "home"
            )
        }
    }
}
