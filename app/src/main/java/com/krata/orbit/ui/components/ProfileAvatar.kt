package com.krata.orbit.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.krata.orbit.R
import com.krata.orbit.util.ProfileImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Circular profile picture. Shows [bitmap] when available and falls back to Orbit's built-in
 * person avatar otherwise, so every user always has a picture.
 */
@Composable
fun ProfileAvatar(
    bitmap: ImageBitmap?,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Profile picture"
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_default_avatar),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Profile picture backed by a photo stored in app-private storage. When [pictureName] is null or
 * the file can no longer be read, the default avatar is shown.
 */
@Composable
fun StoredProfileAvatar(
    pictureName: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Profile picture"
) {
    val context = LocalContext.current
    // Key the state on the photo name: when the photo changes (or is removed) the old bitmap must
    // not linger, otherwise the new image would never be decoded until the screen is recreated.
    var bitmap by remember(pictureName) {
        mutableStateOf(pictureName?.let(ProfileImage::cached))
    }
    LaunchedEffect(pictureName) {
        if (pictureName != null && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                ProfileImage.decode(ProfileImage.file(context, pictureName))
            }
        }
    }
    ProfileAvatar(
        bitmap = bitmap,
        size = size,
        modifier = modifier,
        contentDescription = contentDescription
    )
}

/**
 * Profile picture backed by a photo stored in app-private storage, drawn without a fixed shape so
 * callers can present it square (used by the photo viewer popup).
 */
@Composable
fun StoredProfilePhoto(
    pictureName: String?,
    modifier: Modifier = Modifier,
    contentDescription: String = "Profile picture"
) {
    val context = LocalContext.current
    var bitmap by remember(pictureName) {
        mutableStateOf(pictureName?.let(ProfileImage::cached))
    }
    LaunchedEffect(pictureName) {
        if (pictureName != null && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                ProfileImage.decode(ProfileImage.file(context, pictureName))
            }
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_default_avatar),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
