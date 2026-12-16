package com.deutschlock.app.data

import android.content.Context

data class QuickPeekAvailability(
    val usesLeftToday: Int,
    val cooldownRemainingSeconds: Long,
) {
    val canUse: Boolean get() = usesLeftToday > 0 && cooldownRemainingSeconds == 0L
}

/** Device-wide daily allowance and cooldown for lock-screen quick peeks. */
class QuickPeekManager(context: Context) {
    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "quick_peeks"), Context.MODE_PRIVATE)

    fun availability(nowMillis: Long = System.currentTimeMillis()): QuickPeekAvailability {
        val today = QuickPeekLogic.localDayKey(nowMillis)
        val usedToday = if (prefs.getInt(KEY_DAY, 0) == today) prefs.getInt(KEY_USES, 0) else 0
        return QuickPeekAvailability(
            usesLeftToday = QuickPeekLogic.usesLeftToday(usedToday),
            cooldownRemainingSeconds = QuickPeekLogic.cooldownRemainingSeconds(
                prefs.getLong(KEY_LAST_USED, 0L),
                nowMillis,
            ),
        )
    }

    /** Records a use only when the daily allowance and cooldown both permit it. */
    @Synchronized
    fun tryUse(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val state = availability(nowMillis)
        if (!state.canUse) return false

        val today = QuickPeekLogic.localDayKey(nowMillis)
        val usedToday = if (prefs.getInt(KEY_DAY, 0) == today) prefs.getInt(KEY_USES, 0) else 0
        prefs.edit()
            .putInt(KEY_DAY, today)
            .putInt(KEY_USES, usedToday + 1)
            .putLong(KEY_LAST_USED, nowMillis)
            .apply()
        return true
    }

    companion object {
        private const val KEY_DAY = "day_key"
        private const val KEY_USES = "uses"
        private const val KEY_LAST_USED = "last_used_at"
    }
}
