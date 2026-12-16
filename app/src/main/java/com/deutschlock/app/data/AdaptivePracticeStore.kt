package com.deutschlock.app.data

import android.content.Context

/** Nudges each learner and subject toward a workable challenge, without dropping more than one step at once. */
class AdaptivePracticeStore(context: Context) {
    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "adaptive_practice"), Context.MODE_PRIVATE)

    fun target(subject: String, default: Int = 2): Int = prefs.getInt("target_${subject.key()}", default).coerceIn(1, 5)

    fun record(subject: String, question: Question, correct: Boolean) {
        val key = subject.key()
        val current = target(subject, question.difficulty.coerceIn(1, 5))
        val wrong = prefs.getInt("wrong_$key", 0)
        val right = prefs.getInt("right_$key", 0)
        if (!correct) {
            val misses = wrong + 1
            val lower = if (misses >= 2 || question.difficulty > current + 1) (minOf(current, question.difficulty) - 1).coerceAtLeast(1) else current
            prefs.edit().putInt("wrong_$key", if (lower < current) 0 else misses).putInt("right_$key", 0).putInt("target_$key", lower).apply()
        } else {
            val wins = right + 1
            val raise = if (wins >= 3 && question.difficulty >= current) (current + 1).coerceAtMost(5) else current
            prefs.edit().putInt("wrong_$key", 0).putInt("right_$key", if (wins >= 3) 0 else wins).putInt("target_$key", raise).apply()
        }
    }

    private fun String.key() = lowercase().replace(Regex("[^a-z0-9]+"), "_")
}
