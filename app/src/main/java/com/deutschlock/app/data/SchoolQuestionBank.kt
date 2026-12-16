package com.deutschlock.app.data

import android.content.Context
import org.json.JSONObject

/** Grade-aware questions bundled on device. Difficulty is a gentle 1–5 challenge scale. */
class SchoolQuestionBank(private val context: Context) {
    fun subjects(): List<String> = all().map { it.subject }.distinct().sorted()

    fun all(): List<Question> {
        val text = context.assets.open("school_questions.json").bufferedReader().use { it.readText() }
        val array = JSONObject(text).getJSONArray("questions")
        return (0 until array.length()).map { i ->
            val q = array.getJSONObject(i)
            val opts = q.getJSONArray("options")
            Question(
                id = q.getInt("id"), type = Question.TYPE_CHOICE, level = q.optString("grade", ""),
                difficulty = q.optInt("difficulty", 2).coerceIn(1, 5), prompt = q.getString("prompt"),
                options = List(opts.length()) { opts.getString(it) }, answerIndex = q.getInt("answer"),
                answerWords = emptyList(), subject = q.getString("subject"), explanation = q.optString("explanation", ""),
                promptArabic = q.optString("prompt_ar", ""), promptFrench = q.optString("prompt_fr", ""),
                optionsArabic = q.optJSONArray("options_ar")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                optionsFrench = q.optJSONArray("options_fr")?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList(),
                explanationArabic = q.optString("explanation_ar", ""), explanationFrench = q.optString("explanation_fr", ""),
            )
        }.filter(QuizLogic::isAnswerable)
    }

    fun draw(subject: String, target: Int, recentIds: Set<Int> = emptySet(), dueWrongIds: List<Int> = emptyList(), count: Int = 10): List<Question> {
        val all = all().filter { it.subject.equals(subject, true) }
        if (all.isEmpty()) return emptyList()
        val levelled = all.filter { it.difficulty <= target + 1 }
        val nearby = all.filter { it.difficulty <= target + 2 }
        val pool = when {
            levelled.size >= count -> levelled
            nearby.size >= 5 -> nearby
            else -> all
        }.ifEmpty { all }
        val roundSize = minOf(count, pool.size)
        val due = pool.filter { it.id in dueWrongIds }.shuffled().take(QuizLogic.MAX_SRS_PER_ROUND)
        val dueIds = due.map { it.id }.toSet()
        val fresh = pool.filter { it.id !in recentIds && it.id !in dueIds }.ifEmpty { pool.filter { it.id !in dueIds } }
        return (due + QuizLogic.pickSpread(fresh, (roundSize - due.size).coerceAtLeast(0)).map { QuizLogic.shuffledQuestion(it) }).shuffled()
    }
}
