package com.deutschlock.app.data

import android.content.Context
import java.util.Calendar

/** Persists usage-based access phases and their timed breaks, separately per app. */
class SplitPhaseManager(context: Context) {
    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "split_phases"), Context.MODE_PRIVATE)

    data class State(
        val phaseNumber: Int,
        val phaseStartedAtMillis: Long,
        val breakUntilMillis: Long,
        val phaseOverlayPending: Boolean,
    ) {
        val isOnBreak: Boolean get() = breakUntilMillis > 0L
    }

    /** Returns today's state and advances to the next phase when its break ends. */
    fun state(packageName: String, phaseCount: Int, nowMillis: Long): State {
        val key = KEY_PREFIX + packageName
        val dayKey = todayKey(nowMillis)
        val savedDay = prefs.getInt(key + DAY_SUFFIX, Int.MIN_VALUE)
        if (savedDay != dayKey) {
            prefs.edit()
                .putInt(key + DAY_SUFFIX, dayKey)
                .putInt(key + PHASE_SUFFIX, 1)
                .putLong(key + START_SUFFIX, startOfToday(nowMillis))
                .putLong(key + BREAK_SUFFIX, 0L)
                .putBoolean(key + OVERLAY_SUFFIX, false)
                .apply()
        }
        if (phaseCount <= 1) {
            val todayStart = startOfToday(nowMillis)
            prefs.edit()
                .putInt(key + PHASE_SUFFIX, 1)
                .putLong(key + START_SUFFIX, todayStart)
                .putLong(key + BREAK_SUFFIX, 0L)
                .putBoolean(key + OVERLAY_SUFFIX, false)
                .apply()
            return State(1, todayStart, 0L, false)
        }

        var phase = prefs.getInt(key + PHASE_SUFFIX, 1).coerceIn(1, phaseCount.coerceAtLeast(1))
        var startedAt = prefs.getLong(key + START_SUFFIX, startOfToday(nowMillis))
        var breakUntil = prefs.getLong(key + BREAK_SUFFIX, 0L)
        var overlayPending = prefs.getBoolean(key + OVERLAY_SUFFIX, false)
        if (breakUntil > 0L && nowMillis >= breakUntil) {
            if (phase < phaseCount) {
                phase += 1
                startedAt = breakUntil
                overlayPending = true
            }
            breakUntil = 0L
            prefs.edit()
                .putInt(key + PHASE_SUFFIX, phase)
                .putLong(key + START_SUFFIX, startedAt)
                .putLong(key + BREAK_SUFFIX, 0L)
                .putBoolean(key + OVERLAY_SUFFIX, overlayPending)
                .apply()
        }
        return State(phase, startedAt, breakUntil, overlayPending)
    }

    fun beginBreak(packageName: String, untilMillis: Long) {
        prefs.edit().putLong(KEY_PREFIX + packageName + BREAK_SUFFIX, untilMillis).apply()
    }

    /** The phase-start animation is shown only once, when the next phase is entered. */
    fun consumePhaseOverlay(packageName: String): Boolean {
        val key = KEY_PREFIX + packageName + OVERLAY_SUFFIX
        if (!prefs.getBoolean(key, false)) return false
        prefs.edit().putBoolean(key, false).apply()
        return true
    }

    companion object {
        fun phaseAllowanceMinutes(dailyLimitMinutes: Int, phaseCount: Int, phaseNumber: Int): Int {
            val count = phaseCount.coerceAtLeast(1)
            val phase = phaseNumber.coerceIn(1, count)
            val before = (phase - 1L) * dailyLimitMinutes / count
            val through = phase.toLong() * dailyLimitMinutes / count
            return (through - before).toInt()
        }

        private const val KEY_PREFIX = "app_"
        private const val DAY_SUFFIX = "_day"
        private const val PHASE_SUFFIX = "_phase"
        private const val START_SUFFIX = "_started_at"
        private const val BREAK_SUFFIX = "_break_until"
        private const val OVERLAY_SUFFIX = "_phase_overlay"

        private fun todayKey(nowMillis: Long): Int = Calendar.getInstance().apply {
            timeInMillis = nowMillis
        }.let { it.get(Calendar.YEAR) * 1000 + it.get(Calendar.DAY_OF_YEAR) }

        private fun startOfToday(nowMillis: Long): Long = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
