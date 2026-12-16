package com.deutschlock.app.data

import android.content.Context

/**
 * Friction around the quiz: a cooldown after a fail and a limit on
 * attempts per hour. This slows the user down on purpose; it never
 * blocks them from leaving the app or uninstalling it.
 * All time math lives in [FrictionLogic] so it stays unit-testable.
 */
class FrictionManager(context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "friction"), Context.MODE_PRIVATE)

    fun cooldownRemainingSeconds(): Long =
        FrictionLogic.cooldownRemainingSeconds(
            prefs.getLong(KEY_COOLDOWN_UNTIL, 0L),
            System.currentTimeMillis(),
        )

    fun isCoolingDown(): Boolean = cooldownRemainingSeconds() > 0

    fun recordFailedQuiz() {
        prefs.edit()
            .putLong(KEY_COOLDOWN_UNTIL, FrictionLogic.cooldownUntilAfterFail(System.currentTimeMillis()))
            .apply()
    }

    fun recordPassedQuiz() {
        prefs.edit().putLong(KEY_COOLDOWN_UNTIL, 0L).apply()
    }

    fun canStartQuiz(): Boolean = FrictionLogic.canStartQuiz(
        prefs.getLong(KEY_COOLDOWN_UNTIL, 0L),
        prefs.getInt(KEY_ATTEMPTS, 0),
        prefs.getLong(KEY_HOUR_START, 0L),
        System.currentTimeMillis(),
    )

    fun triesRemaining(): Int = FrictionLogic.triesRemaining(
        prefs.getInt(KEY_ATTEMPTS, 0),
        prefs.getLong(KEY_HOUR_START, 0L),
        System.currentTimeMillis(),
    )

    fun recordQuizAttempt() {
        resetHourIfNeeded()
        prefs.edit().putInt(KEY_ATTEMPTS, prefs.getInt(KEY_ATTEMPTS, 0) + 1).apply()
    }

    private fun resetHourIfNeeded() {
        val hourStart = prefs.getLong(KEY_HOUR_START, 0L)
        if (FrictionLogic.shouldResetHour(hourStart, System.currentTimeMillis())) {
            prefs.edit()
                .putLong(KEY_HOUR_START, System.currentTimeMillis())
                .putInt(KEY_ATTEMPTS, 0)
                .apply()
        }
    }

    companion object {
        private const val KEY_COOLDOWN_UNTIL = "cooldown_until"
        private const val KEY_HOUR_START = "hour_start"
        private const val KEY_ATTEMPTS = "attempts"
        const val COOLDOWN_MINUTES = FrictionLogic.COOLDOWN_MINUTES
        const val MAX_TRIES_PER_HOUR = FrictionLogic.MAX_TRIES_PER_HOUR
    }
}
