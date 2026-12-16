package com.deutschlock.app.data

import android.content.Context

/**
 * Tracks temporary 15-minute unlocks earned by passing the German quiz.
 * All time math lives in [UnlockLogic] so it stays unit-testable.
 */
class UnlockManager(context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "unlocks"), Context.MODE_PRIVATE)

    fun isUnlocked(packageName: String): Boolean =
        UnlockLogic.isUnlocked(
            prefs.getLong(KEY_PREFIX + packageName, 0L),
            System.currentTimeMillis(),
        )

    /** Grants [minutes] of access, replacing any shorter remaining window. */
    fun grantUnlock(packageName: String, minutes: Int = UnlockLogic.UNLOCK_MINUTES) {
        val current = prefs.getLong(KEY_PREFIX + packageName, 0L)
        val until = UnlockLogic.newUnlockUntil(current, System.currentTimeMillis(), minutes)
        if (until > current) {
            prefs.edit().putLong(KEY_PREFIX + packageName, until).apply()
        }
    }

    fun remainingSeconds(packageName: String): Long =
        UnlockLogic.remainingSeconds(
            prefs.getLong(KEY_PREFIX + packageName, 0L),
            System.currentTimeMillis(),
        )

    companion object {
        private const val KEY_PREFIX = "unlocked_until_"
        const val UNLOCK_MINUTES = UnlockLogic.UNLOCK_MINUTES
    }
}
