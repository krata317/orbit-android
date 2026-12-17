package com.krata.orbit.util

/** Recycle-bin timing for notes: deleted notes are purged automatically after seven days. */
object NoteTrash {
    const val RETENTION_DAYS = 7L
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    /** Millis at which a note deleted at [deletedAt] is permanently removed. */
    fun expiryMillis(deletedAt: Long): Long = deletedAt + RETENTION_DAYS * DAY_MILLIS

    /** Whole days remaining before auto-deletion (0 when already due). */
    fun daysLeft(deletedAt: Long, now: Long = System.currentTimeMillis()): Int {
        val remaining = expiryMillis(deletedAt) - now
        if (remaining <= 0L) return 0
        return ((remaining + DAY_MILLIS - 1) / DAY_MILLIS).toInt()
    }
}
