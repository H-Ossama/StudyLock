package com.deutschlock.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Lifetime quiz stats for the Stats screen: quizzes taken and passed,
 * answers correct, distinct questions answered right at least once
 * ("questions practiced"), and unlock minutes earned. Lifetime counters;
 * the Stats screen shows them as all-time numbers.
 */
class QuizStatsStore(context: Context) {

    private val prefs = context.getSharedPreferences(ProfileSession.preferencesName(context, "quiz_stats"), Context.MODE_PRIVATE)

    val quizzesTaken: Int get() = prefs.getInt(KEY_TAKEN, 0)
    val quizzesPassed: Int get() = prefs.getInt(KEY_PASSED, 0)
    val answersCorrect: Int get() = prefs.getInt(KEY_CORRECT, 0)
    val answersTotal: Int get() = prefs.getInt(KEY_TOTAL, 0)
    val unlockMinutesEarned: Int get() = prefs.getInt(KEY_UNLOCK_MINUTES, 0)
    val questionsPracticed: Int
        get() = (prefs.getStringSet(KEY_MASTERED, emptySet()) ?: emptySet()).size

    data class AnswerRecord(val questionId: Int, val correct: Boolean, val date: String)

    fun recordAnswer(questionId: Int, correct: Boolean) {
        val records = JSONArray(prefs.getString(KEY_ANSWERS, "[]"))
        records.put(JSONObject().put("id", questionId).put("correct", correct).put("date", LocalDate.now().toString()))
        // Keep a useful, bounded history on device.
        val start = (records.length() - 500).coerceAtLeast(0)
        val bounded = JSONArray()
        for (i in start until records.length()) bounded.put(records.getJSONObject(i))
        prefs.edit().putString(KEY_ANSWERS, bounded.toString()).apply()
    }

    fun answerHistory(): List<AnswerRecord> {
        val records = JSONArray(prefs.getString(KEY_ANSWERS, "[]"))
        return (0 until records.length()).mapNotNull { i ->
            records.optJSONObject(i)?.let { AnswerRecord(it.optInt("id"), it.optBoolean("correct"), it.optString("date")) }
        }
    }

    fun recordQuiz(passed: Boolean, correctCount: Int, totalCount: Int, correctQuestionIds: List<Int>) {
        val mastered = (prefs.getStringSet(KEY_MASTERED, emptySet()) ?: emptySet())
            .toMutableSet()
        mastered.addAll(correctQuestionIds.map { it.toString() })
        prefs.edit()
            .putInt(KEY_TAKEN, quizzesTaken + 1)
            .putInt(KEY_PASSED, quizzesPassed + if (passed) 1 else 0)
            .putInt(KEY_CORRECT, answersCorrect + correctCount)
            .putInt(KEY_TOTAL, answersTotal + totalCount)
            .putInt(
                KEY_UNLOCK_MINUTES,
                unlockMinutesEarned + if (passed) UnlockLogic.UNLOCK_MINUTES else 0,
            )
            .putStringSet(KEY_MASTERED, mastered)
            .apply()
    }

    companion object {
        private const val KEY_TAKEN = "taken"
        private const val KEY_PASSED = "passed"
        private const val KEY_CORRECT = "correct"
        private const val KEY_TOTAL = "total"
        private const val KEY_UNLOCK_MINUTES = "unlock_minutes"
        private const val KEY_MASTERED = "mastered_ids"
        private const val KEY_ANSWERS = "answer_history"
    }
}
