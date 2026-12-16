package com.deutschlock.app.data

import android.content.Context

/**
 * Spaced repetition for missed quiz questions: each wrong answer is
 * tracked until it has been answered right [SrsLogic.CLEAR_STREAK] times
 * in a row, and due questions get injected into the next rounds.
 */
class WrongAnswersStore(context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "wrong_answers"), Context.MODE_PRIVATE)

    fun streaks(): Map<Int, Int> =
        (prefs.getStringSet(KEY, emptySet()) ?: emptySet()).mapNotNull { entry ->
            val parts = entry.split(':')
            val id = parts.getOrNull(0)?.toIntOrNull()
            val streak = parts.getOrNull(1)?.toIntOrNull()
            if (id != null && streak != null) id to streak else null
        }.toMap()

    fun dueIds(): List<Int> = SrsLogic.dueIds(streaks())

    fun record(questionId: Int, correct: Boolean) {
        val map = streaks().toMutableMap()
        val current = map[questionId] ?: 0
        if (correct) {
            val next = SrsLogic.streakAfterRight(current)
            if (SrsLogic.isCleared(next)) map.remove(questionId) else map[questionId] = next
        } else {
            map[questionId] = SrsLogic.streakAfterWrong()
        }
        prefs.edit()
            .putStringSet(KEY, map.entries.map { "${it.key}:${it.value}" }.toSet())
            .apply()
    }

    companion object {
        private const val KEY = "streaks"
    }
}
