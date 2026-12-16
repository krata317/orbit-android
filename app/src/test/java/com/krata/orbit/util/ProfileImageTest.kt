package com.krata.orbit.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileImageTest {

    private fun jpegBytes(size: Int = 64): ByteArray =
        ByteArray(size).also {
            it[0] = 0xFF.toByte()
            it[1] = 0xD8.toByte()
            it[2] = 0xFF.toByte()
        }

    private fun pngBytes(size: Int = 64): ByteArray =
        ByteArray(size).also {
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A).copyInto(it)
        }

    private fun webpBytes(size: Int = 64): ByteArray =
        ByteArray(size).also {
            "RIFF".encodeToByteArray().copyInto(it, 0)
            "WEBP".encodeToByteArray().copyInto(it, 8)
        }

    @Test
    fun `detects standard image formats`() {
        assertEquals("jpg", ProfileImage.detectExtension(jpegBytes()))
        assertEquals("png", ProfileImage.detectExtension(pngBytes()))
        assertEquals("webp", ProfileImage.detectExtension(webpBytes()))
        assertEquals(null, ProfileImage.detectExtension("hello world".encodeToByteArray()))
        assertEquals(null, ProfileImage.detectExtension(ByteArray(0)))
    }

    @Test
    fun `accepts supported images up to 2 MB`() {
        val jpg = ProfileImage.validate(jpegBytes())
        assertTrue(jpg is ProfileImageResult.Valid && jpg.data.extension == "jpg")

        val max = ProfileImage.validate(pngBytes(ProfileImage.MAX_BYTES))
        assertTrue(max is ProfileImageResult.Valid)
    }

    @Test
    fun `rejects images larger than 2 MB`() {
        val result = ProfileImage.validate(jpegBytes(ProfileImage.MAX_BYTES + 1))
        assertEquals(ProfileImageResult.Invalid(ProfileImageError.TOO_LARGE), result)
    }

    @Test
    fun `rejects unsupported formats`() {
        val gif = "GIF89a".encodeToByteArray() + ByteArray(32)
        assertEquals(
            ProfileImageResult.Invalid(ProfileImageError.UNSUPPORTED_FORMAT),
            ProfileImage.validate(gif)
        )
        val text = "this is not an image".encodeToByteArray()
        assertEquals(
            ProfileImageResult.Invalid(ProfileImageError.UNSUPPORTED_FORMAT),
            ProfileImage.validate(text)
        )
    }

    @Test
    fun `rejects empty files`() {
        assertEquals(
            ProfileImageResult.Invalid(ProfileImageError.UNREADABLE),
            ProfileImage.validate(ByteArray(0))
        )
    }
}
