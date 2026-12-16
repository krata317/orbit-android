package com.krata.orbit.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

/** Validated bytes of a chosen profile photo, ready to be stored. */
class ProfilePictureData(val bytes: ByteArray, val extension: String)

enum class ProfileImageError { TOO_LARGE, UNSUPPORTED_FORMAT, UNREADABLE }

sealed interface ProfileImageResult {
    data class Valid(val data: ProfilePictureData) : ProfileImageResult
    data class Invalid(val error: ProfileImageError) : ProfileImageResult
}

/**
 * Rules and helpers for profile photos. A photo must be a JPG, PNG or WebP image no larger than
 * 2 MB. Everything is stored inside the app's private storage; nothing leaves the device.
 */
object ProfileImage {

    /** Maximum accepted file size for a profile photo (2 MB). */
    const val MAX_BYTES = 2 * 1024 * 1024

    /** Folder inside the app's private files directory that holds profile photos. */
    const val FOLDER = "profile"

    private const val MAX_DECODE_DIMENSION = 512

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private val cache = LruCache<String, ImageBitmap>(4)

    fun errorMessage(error: ProfileImageError): String = when (error) {
        ProfileImageError.TOO_LARGE -> "That photo is larger than 2 MB. Choose a smaller image."
        ProfileImageError.UNSUPPORTED_FORMAT -> "Unsupported file type. Choose a JPG, PNG or WebP image."
        ProfileImageError.UNREADABLE -> "That image could not be read. Try another one."
    }

    /**
     * Checks bytes against Orbit's rules: JPG, PNG or WebP only, and no more than 2 MB.
     * Pure byte inspection, so it can be unit tested without Android.
     */
    fun validate(bytes: ByteArray): ProfileImageResult {
        if (bytes.isEmpty()) return ProfileImageResult.Invalid(ProfileImageError.UNREADABLE)
        val extension = detectExtension(bytes)
            ?: return ProfileImageResult.Invalid(ProfileImageError.UNSUPPORTED_FORMAT)
        if (bytes.size > MAX_BYTES) {
            return ProfileImageResult.Invalid(ProfileImageError.TOO_LARGE)
        }
        return ProfileImageResult.Valid(ProfilePictureData(bytes, extension))
    }

    /** Detects the image format from the file's leading bytes, or null when it is not supported. */
    fun detectExtension(bytes: ByteArray): String? {
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) return "jpg"

        if (bytes.size >= PNG_SIGNATURE.size &&
            bytes.copyOfRange(0, PNG_SIGNATURE.size).contentEquals(PNG_SIGNATURE)
        ) return "png"

        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        ) return "webp"

        return null
    }

    /**
     * Reads a picked image, enforcing the 2 MB cap while streaming so huge files are never loaded
     * fully into memory. Invalid picks return an error describing what was wrong.
     */
    suspend fun readFromUri(context: Context, uri: Uri): ProfileImageResult = withContext(Dispatchers.IO) {
        try {
            var tooLarge = false
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) {
                        tooLarge = true
                        break
                    }
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            } ?: return@withContext ProfileImageResult.Invalid(ProfileImageError.UNREADABLE)

            if (tooLarge) {
                // A non-image that is also huge should report the format problem, not the size.
                return@withContext if (detectExtension(bytes) == null) {
                    ProfileImageResult.Invalid(ProfileImageError.UNSUPPORTED_FORMAT)
                } else {
                    ProfileImageResult.Invalid(ProfileImageError.TOO_LARGE)
                }
            }

            when (val result = validate(bytes)) {
                is ProfileImageResult.Invalid -> result
                is ProfileImageResult.Valid -> {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        ProfileImageResult.Invalid(ProfileImageError.UNREADABLE)
                    } else {
                        result
                    }
                }
            }
        } catch (_: Exception) {
            ProfileImageResult.Invalid(ProfileImageError.UNREADABLE)
        }
    }

    /** Location of a stored photo inside the app's private files directory. */
    fun file(context: Context, name: String): File =
        File(File(context.filesDir, FOLDER), File(name).name)

    /** Returns an already-decoded photo from the small in-memory cache, when present. */
    fun cached(name: String): ImageBitmap? = cache.get(name)

    /** Decodes photo bytes into a display-sized bitmap, or null when unreadable. */
    fun decode(bytes: ByteArray, maxDimension: Int = MAX_DECODE_DIMENSION): ImageBitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return applyExifOrientation(bitmap, orientation).asImageBitmap()
    }

    /** Decodes a stored photo file into a display-sized bitmap, or null when missing/unreadable. */
    fun decode(file: File, maxDimension: Int = MAX_DECODE_DIMENSION): ImageBitmap? {
        cache.get(file.name)?.let { return it }
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val upright = applyExifOrientation(bitmap, orientation)
        val image = upright.asImageBitmap()
        cache.put(file.name, image)
        return image
    }

    /**
     * Camera photos often store their rotation in EXIF metadata instead of rotating the pixels.
     * Applying it here keeps portrait photos upright when shown in the circular avatar.
     */
    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun sampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sample = 1
        while (width / sample > maxDimension || height / sample > maxDimension) sample *= 2
        return sample
    }
}
