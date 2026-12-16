package com.deutschlock.app.data

import android.content.Context

/**
 * Remembers the last [QuizLogic.RECENT_WINDOW] question ids asked, so
 * quizzes do not repeat questions the user just saw.
 */
class RecentQuestionsStore(context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "recent_questions"), Context.MODE_PRIVATE)

    fun recentIds(): List<Int> =
        (prefs.getString(KEY, "") ?: "")
            .split(',')
            .mapNotNull { it.toIntOrNull() }

    fun record(ids: Collection<Int>) {
        val updated = (recentIds() + ids).takeLast(QuizLogic.RECENT_WINDOW)
        prefs.edit().putString(KEY, updated.joinToString(",")).apply()
    }

    companion object {
        private const val KEY = "ids"
    }
}
