package com.krata.orbit.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krata.orbit.R
import com.krata.orbit.ui.components.OrbitButton
import com.krata.orbit.ui.components.OrbitCard
import com.krata.orbit.ui.components.OrbitOutlinedButton
import com.krata.orbit.ui.components.OrbitTextField
import com.krata.orbit.ui.components.OrbitTextButton
import com.krata.orbit.ui.components.ProfileAvatar
import com.krata.orbit.util.PhotoPermission
import com.krata.orbit.util.ProfileImage
import com.krata.orbit.util.ProfileImageError
import com.krata.orbit.util.ProfileImageResult
import com.krata.orbit.util.ProfilePictureData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Branded launch screen. It shows the mark and wordmark while the app's stores open, then hands
 * control back so the activity can continue to onboarding or the dashboard.
 *
 * Timing is intentionally short: the fade finishes in ~280 ms and the hold is 320 ms, so the whole
 * splash lasts about 0.6 s. Navigation is driven by [onFinished], not by a fixed wall-clock delay, so
 * shortening it cannot skip initialisation — the next screen composes only after this returns.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(280))
        delay(320)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OrbitMark(size = 108)
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The Orbit mark on its native black tile, used wherever the logo appears in-app. */
@Composable
fun OrbitMark(size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.24f).dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_orbit_mark),
            contentDescription = "Orbit",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private enum class OnboardingStep { WELCOME, PROFILE }

/**
 * Two-step first-run flow. Step one introduces Orbit's four areas; step two collects the required
 * display name and an optional profile photo. A chosen photo stays in memory until "Get started"
 * is tapped, so leaving the step never writes half-finished data.
 */
@Composable
fun OnboardingScreen(onComplete: (String, ProfilePictureData?) -> Unit) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    var name by rememberSaveable { mutableStateOf("") }
    var pendingPicture by remember { mutableStateOf<ProfilePictureData?>(null) }
    var pendingBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = ProfileImage.readFromUri(context, uri)) {
                    is ProfileImageResult.Valid -> {
                        val bitmap = withContext(Dispatchers.Default) {
                            ProfileImage.decode(result.data.bytes)
                        }
                        if (bitmap != null) {
                            pendingPicture = result.data
                            pendingBitmap = bitmap
                            photoError = null
                        } else {
                            // The file looked like an image but could not be decoded: discard it.
                            photoError = ProfileImage.errorMessage(ProfileImageError.UNREADABLE)
                        }
                    }
                    is ProfileImageResult.Invalid -> {
                        // Reject the pick and keep the previous choice (or the default avatar).
                        photoError = ProfileImage.errorMessage(result.error)
                    }
                }
            }
        }
    }

    val requestPhotoPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (PhotoPermission.isGranted(context) || grants.values.any { it }) {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            photoError = "Photo access is needed to choose a profile picture"
        }
    }

    val choosePhoto = {
        if (PhotoPermission.isGranted(context)) {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            requestPhotoPermission.launch(PhotoPermission.requiredPermissions())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState == OnboardingStep.PROFILE
                val enter = slideInHorizontally(tween(300)) { width -> if (forward) width / 3 else -width / 3 } +
                    fadeIn(tween(220))
                val exit = slideOutHorizontally(tween(300)) { width -> if (forward) -width / 3 else width / 3 } +
                    fadeOut(tween(180))
                enter togetherWith exit
            },
            label = "onboarding_step"
        ) { current ->
            when (current) {
                OnboardingStep.WELCOME -> WelcomePage(
                    onNext = { step = OnboardingStep.PROFILE }
                )

                OnboardingStep.PROFILE -> ProfileSetupPage(
                    name = name,
                    onNameChange = { name = it },
                    bitmap = pendingBitmap,
                    hasPicture = pendingPicture != null,
                    photoError = photoError,
                    onChoosePhoto = {
                        photoError = null
                        choosePhoto()
                    },
                    onRemovePhoto = {
                        pendingPicture = null
                        pendingBitmap = null
                        photoError = null
                    },
                    onBack = {
                        photoError = null
                        step = OnboardingStep.WELCOME
                    },
                    getStartedEnabled = name.isNotBlank() && !submitting,
                    onGetStarted = {
                        if (!submitting) {
                            submitting = true
                            onComplete(name.trim(), pendingPicture)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingPage(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // The column is at least as tall as the viewport, so its content sits in the vertical centre
        // on normal screens, while still scrolling on short ones or with a large font size.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = this.maxHeight)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    OnboardingPage {
        OrbitMark(size = 84)
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Welcome to Orbit",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "One quiet place for the things you keep track of. Everything stays on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        OrbitCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FeatureRow(
                    icon = Icons.Outlined.TaskAlt,
                    title = "Tasks",
                    description = "A daily list that keeps unfinished work in view."
                )
                FeatureRow(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Events",
                    description = "One-off or repeating plans, ready for your calendar."
                )
                FeatureRow(
                    icon = Icons.Outlined.LocalFireDepartment,
                    title = "Habits",
                    description = "Streaks and milestones for the routines you keep."
                )
                FeatureRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Budget",
                    description = "Monthly spending, without the spreadsheet."
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        StepDots(current = 0)
        Spacer(Modifier.height(14.dp))
        OrbitButton(
            text = "Next",
            onClick = onNext,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "No account, no sign-in, no tracking.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProfileSetupPage(
    name: String,
    onNameChange: (String) -> Unit,
    bitmap: ImageBitmap?,
    hasPicture: Boolean,
    photoError: String?,
    onChoosePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onBack: () -> Unit,
    getStartedEnabled: Boolean,
    onGetStarted: () -> Unit
) {
    OnboardingPage {
        Text(
            text = "Make it yours",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))
        ProfileAvatar(
            bitmap = bitmap,
            size = 104.dp,
            contentDescription = "Profile photo preview"
        )

        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrbitOutlinedButton(
                text = if (hasPicture) "Change photo" else "Choose photo",
                onClick = onChoosePhoto,
                icon = Icons.Outlined.PhotoCamera
            )
            if (hasPicture) {
                OrbitTextButton(text = "Remove", onClick = onRemovePhoto)
            }
        }
        if (photoError != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = photoError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(22.dp))
        OrbitTextField(
            value = name,
            onValueChange = onNameChange,
            label = "Your name",
            placeholder = "e.g. Aarav",
            imeAction = ImeAction.Done
        )

        Spacer(Modifier.height(26.dp))
        StepDots(current = 1)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OrbitOutlinedButton(
                text = "Back",
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            OrbitButton(
                text = "Get started",
                onClick = onGetStarted,
                enabled = getStartedEnabled,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StepDots(current: Int, total: Int = 2) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Step ${current + 1} of $total"
        }
    ) {
        repeat(total) { index ->
            val active = index == current
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (active) 24.dp else 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
